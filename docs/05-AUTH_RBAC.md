# Auth, Roles & Permissions

**Status:** Draft update — aligned with [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md)  
**Roles are only three.** What a tenant may use is controlled by Platform Admin module entitlements. Org Admin has full access to that entitled set. Staff access is controlled by **tenant-defined designations** (permission templates) within that set. Runtime STAFF checks still read materialized `staff_feature` rows copied from the designation.

---

## 1. Auth approach

- Spring Security + JWT (stateless); passwords with BCrypt
- JWT carries `tenantId` + `role` (+ staff permission codes for `STAFF`)
- Usernames globally unique; login is username + password only
- Angular: login, auth interceptor, route guards, entitlement- and permission-aware nav
- Backend is the source of truth for authorization

Tenancy details: [08-MULTI_TENANT.md](08-MULTI_TENANT.md).  
Commercial modules/features and designations: [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md).

---

## 2. Roles (only these three)

| Code | Display name | Scope | Purpose |
|------|--------------|--------|---------|
| `PLATFORM_ADMIN` | Platform Admin | Cross-tenant | Super admin of the application: institutes, first Org Admin, tenant **module** entitlements |
| `ORG_ADMIN` | Org Admin | One institute | **Exactly one** per organization. Full access to every module/feature Platform Admin enabled for that tenant. Creates designations and Staff; assigns each Staff a designation. |
| `STAFF` | Staff | One institute | Many per organization. Created by Org Admin with a designation. Can use only the features on that designation, and only within the tenant’s entitled set. |

- One role per user
- Nobody in a tenant can create `PLATFORM_ADMIN`
- Org Admin cannot create another `ORG_ADMIN` (platform creates the single Org Admin)
- Staff cannot manage other staff, designations, or institute entitlements
- Names like Registrar / Manager / Front Desk are **designations**, not additional values of `user_account.role`

---

## 3. Access layers

```mermaid
flowchart TD
  platform[PLATFORM_ADMIN] -->|enables modules| tenantEntitlement[Tenant entitlements]
  tenantEntitlement --> orgAdmin[ORG_ADMIN full access to entitled set]
  orgAdmin -->|defines| designations[Tenant designations]
  designations -->|materialized grants| staff[STAFF users]
```

| Layer | Who sets it | Meaning |
|-------|-------------|---------|
| **Tenant entitlement** | `PLATFORM_ADMIN` | Which modules (packages) this organization has purchased / may use |
| **Designation template** | `ORG_ADMIN` | Named, tenant-local map of entitled features → Off / READ / WRITE |
| **Staff permission** | From designation | Runtime `staff_feature` rows copied from the staff user’s designation |

**Rules:**

1. If a feature is **not entitled** for the tenant → nobody in the org (including Org Admin) can use it.
2. When Platform Admin entitles modules (and creates the Org Admin), `ORG_ADMIN` automatically has **full** access to all entitled features — no designation and no per-feature rows required.
3. `STAFF` receives permissions only through a **designation**, and only for features that are entitled and assignable to staff.
4. Staff with no grants can still use always-on personal features: own profile / change password (and optionally own activity if that feature is entitled and on their designation).
5. Designations from one organization are **never** visible or reusable by another organization.

---

## 4. Access level on designation / Staff grants

Each designation ↔ feature grant (and the copied Staff ↔ feature grant) carries an access mode:

| Access | Meaning |
|--------|---------|
| `READ` | View / list / open related screens; no create/update/delete |
| `WRITE` | Full operate on that feature (implies read) |

Org Admin maintains these on the **Designations** screens. Assigning or changing a staff designation re-applies the template. Editing a designation’s permissions re-syncs all Staff on that designation. Per-staff overrides are out of scope for this version.

---

## 5. Capability summary by role

| Capability | Platform Admin | Org Admin | Staff |
|------------|:--------------:|:---------:|:-----:|
| Institutes (tenants CRUD) | Yes | — | — |
| Create the single Org Admin for an institute | Yes | — | — |
| Grant tenant modules | Yes | — | — |
| Institute settings (within entitled features) | — | Yes | Only if granted via designation |
| Manage designations | — | Yes* | — |
| Create / edit / deactivate Staff | — | Yes* | — |
| Assign Staff designation (permissions follow) | — | Yes* | — |
| Academic / students / fees / teachers / salaries / reports / logs | — | All entitled | Only designation features + access |
| Own profile / password | Own | Own | Own |

\*Requires Staff management features to be entitled for the tenant (`MODULE_STAFF`).

---

## 6. Seed users

| Username | Password | Role | Tenant |
|----------|----------|------|--------|
| `platform` | `platform123` | `PLATFORM_ADMIN` | — |
| `admin` | `admin123` | `ORG_ADMIN` | Demo Tuition Center (`demo`) |

Change passwords outside local demos.

---

## 7. Implementation notes

- JWT / Spring authority: `ROLE_PLATFORM_ADMIN`, `ROLE_ORG_ADMIN`, `ROLE_STAFF`
- `user_account.role` remains `VARCHAR(30)` with only the three roles above
- `user_account.designation_id` for STAFF; tables `designation`, `designation_feature`
- Runtime authorization for STAFF uses materialized `staff_feature` after designation copy
- Startup migrator: map legacy `MANAGER` / `REGISTRAR` / `FINANCE` / `REPORTS` / `ADMIN` → `STAFF` (or `ORG_ADMIN` where appropriate); drop multiple Org Admins if any exist beyond one per tenant
- Enforce **entitlement then permission** on the backend; hide nav/actions in the UI to match
- Staff permissions loaded at login (or via `/api/auth/me`) as feature codes + access

---

## 8. Out of scope

- New system roles (Manager, Registrar, etc. as `user_account.role` values)
- Multiple Org Admins per tenant
- Multiple roles per user
- Per-staff permission overrides on top of designation (backlog)
- Per-field permissions finer than feature + READ/WRITE
- Refresh tokens / MFA / email password reset
- Platform impersonation of a tenant user
