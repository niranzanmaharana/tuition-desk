# Auth, Roles & Permissions

**Status:** Locked for implementation  
**Roles are predefined** — same codes and permissions for every institute. No per-tenant customization.

---

## 1. Auth approach

- Spring Security + JWT (stateless); passwords with BCrypt
- JWT carries `tenantId` + `role`; all business data scoped by tenant
- Usernames globally unique; login is username + password only
- Angular: login, auth interceptor, route guards, role-based nav
- Backend is the source of truth for authorization

Tenancy details: [08-MULTI_TENANT.md](08-MULTI_TENANT.md).

---

## 2. Roles (only these four)

| Code | Display name | Scope | Purpose |
|------|--------------|--------|---------|
| `PLATFORM_ADMIN` | Platform Admin | Cross-tenant | Manage institutes; create first Org Admin |
| `ORG_ADMIN` | Org Admin | One institute | Full access in the institute, including staff users and settings |
| `MANAGER` | Manager | One institute | Day-to-day operations; everything except institute settings and other users’ activity logs |
| `REGISTRAR` | Registrar | One institute | Desk work: view academics & enrolled students; register students; record payments |

- One role per user
- Org Admin may assign `MANAGER` or `REGISTRAR` (and additional `ORG_ADMIN` accounts)
- Nobody in a tenant can create `PLATFORM_ADMIN`

---

## 3. Defaults for every staff role

These apply to **ORG_ADMIN**, **MANAGER**, and **REGISTRAR**:

| Capability | Access |
|------------|--------|
| Update own profile | Yes |
| Change own password | Yes |
| Reports / dashboards | **Read only** |
| Own activity logs | **Read only** |
| Other users’ activity logs | **ORG_ADMIN only** |

---

## 4. Permission matrix

Legend: **F** = full · **R** = read · **—** = no access · **Own** = self only

| Area | Platform Admin | Org Admin | Manager | Registrar |
|------|:--------------:|:---------:|:-------:|:---------:|
| Institutes (tenants CRUD) | F | — | — | — |
| Create first Org Admin for an institute | F | — | — | — |
| Staff users (create / edit / deactivate / assign role) | — | F | — | — |
| Institute settings (name, contact, logo) | — | F | — | — |
| Subjects | — | F | F | R |
| Courses | — | F | F | R |
| Batches | — | F | F | R* |
| Students — register | — | F | F | F |
| Students — view enrolled | — | F | F | R |
| Students — edit / deactivate / bulk upload | — | F | F | — |
| Enrollments | — | F | F | — |
| Fee payments (record, receipt) | — | F | F | F |
| Reports | — | R | R | R |
| Activity logs — own | — | Own | Own | Own |
| Activity logs — others | — | F | — | — |
| Own profile / password | Own | Own | Own | Own |

\*Registrar may see batch info in read-only form where it appears on enrolled student / payment screens; no batch create/edit.

### Manager (summary)

Has **all institute operational access** (academics, students, enrollments, fees, reports, own logs) **except**:

- Institute settings
- Staff user management
- Other users’ activity logs

### Registrar (summary)

- **Read:** subjects, courses, enrolled students (and batch context as above)
- **Write:** register student, record fee payment
- **No:** academic create/edit, enrollments, student edit/bulk, institute settings, staff users, others’ logs

### Org Admin (summary)

Everything in the institute, including settings, staff users, and all activity logs.

---

## 5. Seed users

| Username | Password | Role | Tenant |
|----------|----------|------|--------|
| `platform` | `platform123` | `PLATFORM_ADMIN` | — |
| `admin` | `admin123` | `ORG_ADMIN` | Demo Tuition Center (`demo`) |

Change passwords outside local demos.

---

## 6. Implementation notes

- Replace current enum values `ADMIN` → `ORG_ADMIN`; drop `FINANCE` and `REPORTS`
- Keep `REGISTRAR`; add `MANAGER`
- Enforce the matrix on the **backend** first; hide nav/actions in the UI to match
- JWT / Spring authority: `ROLE_PLATFORM_ADMIN`, `ROLE_ORG_ADMIN`, `ROLE_MANAGER`, `ROLE_REGISTRAR`
- `user_account.role` is stored as `VARCHAR(30)` (not MySQL ENUM) so role renames do not truncate
- Startup migrator remaps legacy `ADMIN` / `FINANCE` / `REPORTS` rows once

---

## 7. Out of scope

- Per-institute custom roles or permission toggles
- Multiple roles per user
- Per-field permissions
- Refresh tokens / MFA / email password reset
- Platform impersonation of a tenant user
