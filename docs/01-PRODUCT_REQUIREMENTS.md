# Product Requirements — TuitionDesk v2

## 1. Purpose

TuitionDesk is a **multi-tenant** tuition-center management app. Each tenant is an independent tuition center. Within a center, organizers register academic structure and people, record monthly student fees and teacher salaries via sheet-style grids, view payment/salary history, and use a basic monthly financial summary — with multi-user login and role-based access.

## 2. Goals (v2)

- **Multi-tenant isolation**: many tuition centers on one deployment; no cross-tenant data leaks ([08-MULTI_TENANT.md](08-MULTI_TENANT.md))
- Register **Classes** (academic grades), **Subjects**, **Batches**, **Students**, and **Teachers** (per tenant)
- Set **monthly course fee** when creating/editing a student
- Set **monthly salary** when creating/editing a teacher
- Record monthly **student payments** and **teacher salaries** in a sheet-like window (one month, many rows)
- View **payment history** from student list/detail and **salary history** from teacher list/detail
- **Login** with tenant code + users and **roles** controlling operations
- Keep a **simple monthly summary** (fees collected vs salaries paid) per tenant

## 3. Non-Goals (v2)

- Attendance of class days (fee/salary **sheet ≠ attendance**) → [07-FUTURE_BACKLOG.md](07-FUTURE_BACKLOG.md)
- SMS/email reminders
- PDF/Excel export
- Online payment gateways
- Partial payments across multiple receipts for the same month (one record per person per month; amount may be adjusted)
- Tenant billing, self-signup, custom domains, platform impersonation → backlog / multi-tenant out-of-scope section

## 4. Actors & Roles

Predefined roles (same for every institute). Full matrix: [05-AUTH_RBAC.md](05-AUTH_RBAC.md).

| Role | Scope | Purpose |
|------|--------|---------|
| **PLATFORM_ADMIN** | Cross-tenant | Create/manage institutes and first Org Admin |
| **ORG_ADMIN** | One institute | Full access, including staff users and settings |
| **MANAGER** | One institute | Operations (all except institute settings and others’ activity logs) |
| **REGISTRAR** | One institute | View academics & enrolled students; register students; record payments |

A user has exactly one role. Org Admin assigns `MANAGER` / `REGISTRAR` / additional `ORG_ADMIN` in their institute only (never `PLATFORM_ADMIN`).

## 5. Functional Requirements

### 5.0 Multi-tenancy

| ID | Requirement |
|----|-------------|
| FR-MT1 | PLATFORM_ADMIN can create a Tenant (`name`, unique `code`) and deactivate it. |
| FR-MT2 | Login is **username + password** only; usernames are globally unique; tenant is resolved from the user. |
| FR-MT3 | All business data is stored with `tenantId`; APIs scope by JWT tenant. |
| FR-MT4 | Accessing another tenant’s resource by id returns **404**. |
| FR-MT5 | Class/subject names unique **per tenant**; usernames unique **globally**; tenant `code` unique globally. |
| FR-MT6 | Seed: PLATFORM_ADMIN + demo tenant + demo ADMIN (see multi-tenant doc). |

### 5.1 Academic structure

| ID | Requirement |
|----|-------------|
| FR-C1 | Admin/Registrar can CRUD **Classes** (e.g. Grade 8, Grade 10). Name unique **per tenant**. |
| FR-S1 | Admin/Registrar can CRUD **Subjects** (e.g. Math, Physics). Name unique **per tenant**. |
| FR-B1 | Admin/Registrar can CRUD **Batches**. A Batch belongs to one Class, one Subject, optionally one Teacher, and has schedule text and status. |
| FR-B2 | Batch display name can be free text (e.g. `G10 Math Evening`) or derived for display as `Class + Subject + schedule`. |

### 5.2 Students

| ID | Requirement |
|----|-------------|
| FR-ST1 | Register student with profile fields + **monthlyCourseFee** (required, > 0). |
| FR-ST2 | Assign student to **one or more Batches** (enrollment) in the same tenant. |
| FR-ST3 | Soft-deactivate (status INACTIVE) instead of hard delete when payments exist. |
| FR-ST4 | Student list shows fee and actions: Edit, History, (role permitting). |
| FR-ST5 | Payment history viewable from list and detail. |

### 5.3 Teachers

| ID | Requirement |
|----|-------------|
| FR-T1 | Register teacher with profile + **monthlySalary** (required, ≥ 0). |
| FR-T2 | Teacher may be linked as optional teacher on one or more Batches. |
| FR-T3 | Soft-deactivate supported. |
| FR-T4 | Teacher list shows salary and History action. |

### 5.4 Monthly fee payments (students)

| ID | Requirement |
|----|-------------|
| FR-P1 | **Payment sheet**: select month (YYYY-MM); show active students as rows (current tenant). |
| FR-P2 | Each row: name, batch summary, expected fee, paid checkbox/status, amount (default = course fee), method, notes. |
| FR-P3 | Save marks/creates payment for that student+month; one payment record per student per month. |
| FR-P4 | Unchecking / clearing can remove or void that month’s payment (FINANCE/ADMIN only). |
| FR-P5 | Duplicate student+month is rejected by API. |

### 5.5 Monthly salary payments (teachers)

| ID | Requirement |
|----|-------------|
| FR-Y1 | **Salary sheet**: select month; show active teachers as rows. |
| FR-Y2 | Each row: name, expected salary, paid status, amount (default = monthlySalary), method, notes. |
| FR-Y3 | Salary months auto-allocate from join date (fee-style); open month filled first, amounts may span months. |

### 5.6 Reports

| ID | Requirement |
|----|-------------|
| FR-R1 | Monthly summary for selected month (current tenant only): total fees collected, total salaries paid, net, paid/unpaid counts. |
| FR-R2 | Drop the old multi-report dashboard complexity; history lives on people screens. |

### 5.7 Auth

| ID | Requirement |
|----|-------------|
| FR-A1 | Login with username + password; JWT includes role and tenantId. |
| FR-A2 | Seed PLATFORM_ADMIN, demo tenant, and demo ADMIN on first run. |
| FR-A3 | Tenant ADMIN manages users in own tenant; PLATFORM_ADMIN manages tenants (+ first admin). |
| FR-A4 | Frontend hides nav/actions by role; backend enforces authorization and tenant scope. |

## 6. Business Rules

1. **Course fee** is stored on the Student (not auto-summed from batches).
2. **Salary** is stored on the Teacher (fixed monthly in v2).
3. Sheet amount defaults from stored fee/salary but may be overridden for that month.
4. Inactive students/teachers do not appear on new month sheets by default; historical payments remain.
5. **Tenant isolation** is mandatory on every query and write ([08-MULTI_TENANT.md](08-MULTI_TENANT.md)).
6. H2 in-memory remains acceptable for v2 local demo; document that data resets on restart.

## 7. Success Criteria

- PLATFORM_ADMIN can create a second tenant; its data never appears in the demo tenant session.
- Organizer can set up Class → Subject → Batch, enroll students, assign teachers within a tenant.
- Finance user can mark a full month of fees and salaries in one sheet screen each.
- History is reachable from student/teacher lists.
- Non-ADMIN users cannot perform actions outside their role; no cross-tenant access by ID.
