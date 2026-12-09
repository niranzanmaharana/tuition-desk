# UI Flows — TuitionDesk v2

## 1. Navigation (role-aware)

Canonical permissions: [05-AUTH_RBAC.md](05-AUTH_RBAC.md). Staff nav follows **designation** grants within entitled modules ([09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md)).

| Nav item | PLATFORM_ADMIN | ORG_ADMIN | STAFF |
|----------|:--------------:|:---------:|:-----:|
| Institutes (tenants) | Yes | — | — |
| Institute settings | — | Yes | — |
| Designations | — | Yes* | — |
| Staff users | — | Yes* | — |
| Reports / dashboard | — | Yes | If granted |
| Subjects / courses / batches | — | Yes | If granted |
| Students / enrollments / fees | — | Yes | If granted |
| Salaries | — | Yes | If granted |
| Activity logs | — | Yes | If granted |
| Profile / password | Own | Own | Own |
| Login / Logout | All | All | All |

\*Requires Staff module entitled. Header shows **tenant name** for tenant users. Unauthenticated users see only Login.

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

### 2.4 Salary payments
- **List** (`/salaries`) — staff, date, month, amount, method, reference; actions: View, Delete (latest month only)
- **Form** (`/salaries/new`) — payable staff + amount + method; months auto-allocated like fees with open-month preview
- **Detail** (`/salaries/:id`) — read-only payment fields with link to staff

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

Year grid for payable staff (mirrors student fee payment sheet):
- Rows: active STAFF with monthly salary &gt; 0 / join meta
- Columns: Jan–Dec with PAID / PARTIAL / PENDING / N/A (before join)
- Click Due/Partial to record salary with open-month allocation preview

### 2.7 Monthly summary

- Month picker
- Cards/metrics: fees collected, salaries paid, net, students paid/unpaid, staff paid/unpaid
- Optional short tables of unpaid students / unpaid staff

### 2.8 Designations (ORG_ADMIN)

- **List** — tenant-local designations (e.g. Registrar, Manager, Front Desk); actions: Edit permissions, Deactivate
- **Form** — name, description, permission matrix (entitled assignable features → Off / READ / WRITE)
- Saving permissions re-syncs all Staff on that designation (confirm in UI)
- Designations are never shared with other organizations

### 2.9 Staff users (ORG_ADMIN)

- **List** — staff accounts; context: Edit, change designation / view access, Deactivate
- **Form** — username, password, profile fields; **designation** required on create; editable later
- Permissions are applied from the designation (not free-form per user in this version)

## 3. Key User Journeys

### Journey 0 — Onboard a new tuition center
1. PLATFORM_ADMIN logs in
2. Creates tenant, enables modules, and creates the single ORG_ADMIN (full entitled access automatically)
3. ORG_ADMIN logs in, creates designations, then Staff, and starts Journey A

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
2. Marks staff paid, saves
3. History available from Salaries list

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
