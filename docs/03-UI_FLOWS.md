# UI Flows — TuitionDesk v2

## 1. Navigation (role-aware)

Canonical permissions: [05-AUTH_RBAC.md](05-AUTH_RBAC.md).

| Nav item | PLATFORM_ADMIN | ORG_ADMIN | MANAGER | REGISTRAR |
|----------|:--------------:|:---------:|:-------:|:---------:|
| Institutes (tenants) | Yes | — | — | — |
| Institute settings | — | Yes | — | — |
| Staff users | — | Yes | — | — |
| Reports / dashboard | — | Read | Read | Read |
| Subjects / courses / batches | — | Full | Full | Read |
| Students | — | Full | Full | Register + view enrolled |
| Teachers | — | Full | Full | Read |
| Salary payments | — | Full | Full | Record |
| Enrollments | — | Full | Full | — |
| Fee payments | — | Full | Full | Record |
| Activity logs | — | All | Own only | Own only |
| Profile / password | All | Own | Own | Own |
| Login / Logout | All | All | All | All |

Header shows **tenant name** for tenant users. Unauthenticated users see only Login.

## 2. Screen Inventory

### 2.1 Auth & platform
- **Login** — username, password (tenant inferred); tenant users → Students; PLATFORM_ADMIN → Tenants.
- **Tenants** (PLATFORM_ADMIN) — list/create/deactivate; action to set first ORG_ADMIN credentials.
- **Update profile** (`/profile`) — page showing all account fields; **first/last name** and **profile photo** editable; username, role, tenant name/code **read-only**. Opened from the account menu.
- **Change password** (`/change-password`) — dedicated page (not a dialog) from the account menu.

### 2.2 Masters
- **Class list / form** — CRUD
- **Subject list / form** — CRUD
- **Batch list / form** — select Class, Subject, optional Teacher, schedule, name

### 2.3 Students
- **List** — columns: name, contact, batches (summary), monthly fee, status; actions: View, Edit, **History**, Deactivate
- **Form** — profile + monthlyCourseFee + multi-select Batches
- **Detail** — profile, enrollments, recent payments link
- **History** — table of FeePayments for that student (from list action or detail)

### 2.4 Teachers
- **List** (`/teachers`) — name, contact, join date, monthly salary, status; actions: View, Edit, Deactivate
- **Form** (`/teachers/new`, `/teachers/:id/edit`) — profile + monthlySalary (required, ≥ 0) + status on edit
- **Detail** (`/teachers/:id`) — profile + salary history table; action to record salary

### 2.4b Salary payments
- **List** (`/salaries`) — teacher, date, month, amount, method, reference; actions: View, Delete (latest month only)
- **Form** (`/salaries/new`) — teacher + amount (defaults to monthlySalary) + method; months auto-allocated like fees with open-month preview
- **Detail** (`/salaries/:id`) — read-only payment fields with link to teacher

### 2.5 Payment sheet (attendance-sheet style)

```
Month: [ 2026-11 ▼ ]     [ Save all changes ]

| Paid | Student        | Batches           | Expected | Amount | Method | Notes |
|------|----------------|-------------------|----------|--------|--------|-------|
| [x]  | Anita Sharma   | G10 Math Eve      | 2000     | 2000   | Cash   |       |
| [ ]  | Ravi Kumar     | G10 Phy + Math    | 3500     | 3500   |        |       |
```

**Behavior:**
1. Load active students + existing payments for selected month.
2. Rows with payment already saved show Paid checked and stored amount/method.
3. Checking Paid prefills Amount from `monthlyCourseFee` if empty.
4. Save sends bulk upsert for changed rows (or row-level save).
5. Unpaid rows with no prior record are left empty (no create).

### 2.6 Salary sheet (`/salary-sheet`)

Year grid for active teachers (mirrors student fee payment sheet):
- Rows: teachers with monthly salary / join meta
- Columns: Jan–Dec with PAID / PARTIAL / PENDING / N/A (before join)
- Click Due/Partial to record salary with open-month allocation preview

### 2.7 Monthly summary

- Month picker
- Cards/metrics: fees collected, salaries paid, net, students paid/unpaid, teachers paid/unpaid
- Optional short tables of unpaid students / unpaid teachers

### 2.8 Users (ADMIN)

- List users, create user (username, password, role), deactivate, change role

## 3. Key User Journeys

### Journey 0 — Onboard a new tuition center
1. PLATFORM_ADMIN logs in with tenant code `platform`
2. Creates tenant (name + code) and first ADMIN user
3. Tenant ADMIN logs in with that **tenant code** and starts Journey A

### Journey A — Set up a new subject offering
1. Create Class `Grade 10` (if missing)
2. Create Subject `Mathematics` (if missing)
3. Create Batch linked to Class + Subject + Teacher + schedule
4. Enroll students into Batch when registering or editing students

### Journey B — Monthly fee collection
1. FINANCE opens Fee sheet, selects month
2. Marks paid students, adjusts amount if needed, chooses method
3. Saves sheet
4. Optionally opens a student’s History from Students list to verify

### Journey C — Monthly salary payout
1. FINANCE opens Salary sheet for the month
2. Marks teachers paid, saves
3. History available from Teachers list

## 4. Frontend Structure (target)

```
src/app/
  core/           auth guards, interceptors, role directives, tenant display
  models/
  services/
  components/
    auth/
    tenants/      PLATFORM_ADMIN only
    class/
    subject/
    batch/
    student/      (+ history dialog or route)
    teacher/      (+ history)
    fee-sheet/
    salary-sheet/
    summary/
    users/
```

Replace primary UX of one-by-one [`fee-payment-form`](tuition-desk-ui/src/app/components/fee-payment/fee-payment-form/) with **fee-sheet**; keep old list as optional admin audit or merge into history views.

## 5. UX Notes

- Sheet is the primary recording UI (grid), not a card-heavy dashboard.
- History opens as a side panel, dialog, or `/students/:id/payments` route — prefer dedicated route for deep-linking.
- Show clear empty states when no classes/batches exist yet (guide registrar to create structure first).
