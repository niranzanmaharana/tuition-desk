# Auth, Roles & Permissions

**Status:** Draft update — aligned with [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md)  
**Roles are only three.** What a tenant may use is controlled by Platform Admin entitlements; what a Staff user may use is controlled by Org Admin permission grants within that entitlement set.

---

## 1. Auth approach

- Spring Security + JWT (stateless); passwords with BCrypt
- JWT carries `tenantId` + `role` (+ staff permission codes for `STAFF`)
- Usernames globally unique; login is username + password only
- Angular: login, auth interceptor, route guards, entitlement- and permission-aware nav
- Backend is the source of truth for authorization

Tenancy details: [08-MULTI_TENANT.md](08-MULTI_TENANT.md).  
Commercial modules/features: [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md).

---

## 2. Roles (only these three)

| Code | Display name | Scope | Purpose |
|------|--------------|--------|---------|
| `PLATFORM_ADMIN` | Platform Admin | Cross-tenant | Super admin of the application: institutes, first Org Admin, tenant module/feature entitlements |
| `ORG_ADMIN` | Org Admin | One institute | **Exactly one** per organization. Full access to every module/feature Platform Admin enabled for that tenant. Creates Staff and assigns their permissions. |
| `STAFF` | Staff | One institute | Many per organization. Created by Org Admin. Can use only the features Org Admin assigned, and only within the tenant’s entitled set. |

- One role per user
- Nobody in a tenant can create `PLATFORM_ADMIN`
- Org Admin cannot create another `ORG_ADMIN` (platform creates the single Org Admin)
- Staff cannot manage other staff or institute entitlements

---

## 3. Two layers of access

```mermaid
flowchart TD
  platform[PLATFORM_ADMIN] -->|grants modules and features| tenantEntitlement[Tenant entitlements]
  tenantEntitlement --> orgAdmin[ORG_ADMIN full access to entitled set]
  orgAdmin -->|assigns subset to each| staff[STAFF user permissions]
```

| Layer | Who sets it | Meaning |
|-------|-------------|---------|
| **Tenant entitlement** | `PLATFORM_ADMIN` | Which modules/features this organization has purchased / may use |
| **Staff permission** | `ORG_ADMIN` | Which of those entitled features a given Staff user may use (and whether read or write) |

**Rules:**

1. If a feature is **not entitled** for the tenant → nobody in the org (including Org Admin) can use it.
2. `ORG_ADMIN` automatically has **full** access to all entitled features (no per-feature rows required).
3. `STAFF` may only receive permissions for features that are **enabled** on the tenant.
4. Staff with no grants can still use always-on personal features: own profile / change password (and optionally own activity if that feature is entitled and granted).

---

## 4. Access level on Staff grants

Each Staff ↔ feature grant carries an access mode:

| Access | Meaning |
|--------|---------|
| `READ` | View / list / open related screens; no create/update/delete |
| `WRITE` | Full operate on that feature (implies read) |

Org Admin picks from the tenant’s entitled feature list when creating or editing a Staff user.

---

## 5. Capability summary by role

| Capability | Platform Admin | Org Admin | Staff |
|------------|:--------------:|:---------:|:-----:|
| Institutes (tenants CRUD) | Yes | — | — |
| Create the single Org Admin for an institute | Yes | — | — |
| Grant tenant modules / features | Yes | — | — |
| Institute settings (within entitled features) | — | Yes | Only if granted |
| Create / edit / deactivate Staff | — | Yes* | — |
| Assign Staff feature permissions | — | Yes* | — |
| Academic / students / fees / teachers / salaries / reports / logs | — | All entitled | Only granted features + access |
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
- `user_account.role` remains `VARCHAR(30)`
- Startup migrator: map legacy `MANAGER` / `REGISTRAR` / `FINANCE` / `REPORTS` / `ADMIN` → `STAFF` (or `ORG_ADMIN` where appropriate); drop multiple Org Admins if any exist beyond one per tenant
- Enforce **entitlement then permission** on the backend; hide nav/actions in the UI to match
- Staff permissions loaded at login (or via `/api/auth/me`) as feature codes + access

---

## 8. Out of scope

- Predefined Manager / Registrar roles (replaced by Staff + feature grants)
- Multiple Org Admins per tenant
- Multiple roles per user
- Per-field permissions finer than feature + READ/WRITE
- Refresh tokens / MFA / email password reset
- Platform impersonation of a tenant user
