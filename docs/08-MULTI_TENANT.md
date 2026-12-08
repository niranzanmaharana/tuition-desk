# Multi-Tenancy — TuitionDesk v2 (In Scope)

Multi-tenant is a **core v2 requirement**, not a future add-on. One deployment serves many independent tuition centers with strict data isolation.

## 1. Goals

- Each **Tenant** = one tuition center / organization
- All business data (classes, subjects, batches, students, teachers, fees, salaries, users) belongs to exactly one tenant
- Users of tenant A never see tenant B’s data
- A platform operator can create tenants and their first admin without mixing center data

## 2. Isolation Model

**Shared database, shared schema, `tenant_id` on every tenant-owned row** (row-level tenancy).

| Rule | Detail |
|------|--------|
| Tenant context | Taken from JWT after login; never trusted from client body alone |
| Reads/writes | Services always filter/set `tenantId` from the authenticated principal |
| Cross-tenant access | Forbidden for ORG_ADMIN / MANAGER / REGISTRAR |
| Platform ops | **PLATFORM_ADMIN** only — manages tenants; does not day-to-day operate a center’s fees |

## 3. Tenant Entity

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| name | String | Display name, e.g. `Bright Minds Tuition` |
| code | String | Unique slug for login, e.g. `bright-minds` (lowercase, URL-safe) |
| status | String | ACTIVE / INACTIVE |
| createdDate | LocalDateTime | |

Inactive tenant → users cannot log in.

## 4. What Carries `tenantId`

All of:

- TuitionClass, Subject, Batch, Enrollment  
- Student, Teacher  
- FeePayment, SalaryPayment  
- User (except PLATFORM_ADMIN, see below)

**Uniqueness is per tenant**, e.g.:

- `(tenantId, name)` unique on Class, Subject  
- `username` unique **globally** on User  

- Fee: still one payment per student per month (student already implies tenant)

## 5. Roles

Canonical matrix: [05-AUTH_RBAC.md](05-AUTH_RBAC.md).

| Role | Scope | Purpose |
|------|--------|---------|
| **PLATFORM_ADMIN** | Cross-tenant | Create/deactivate institutes; create first Org Admin |
| **ORG_ADMIN** | Single tenant | Full access within institute |
| **MANAGER** | Single tenant | Operations except settings / others’ activity logs |
| **REGISTRAR** | Single tenant | Register students, record payments, limited read |

- PLATFORM_ADMIN users have **`tenantId = null`**
- All other users **must** have a non-null `tenantId`

## 6. Login

Usernames are **globally unique**. Login is username + password only; the server resolves the tenant from the user record.

**Request:**
```json
{
  "username": "admin",
  "password": "admin123"
}
```

**JWT claims:** `sub` (username), `uid`, `role`, `tenantId` (null for platform), `tenantCode`, `tenantName`.

**Response:** token + user profile including `tenantId`, `tenantName`, `tenantCode`, `role`.

## 7. API Impact

| Area | Behavior |
|------|----------|
| Most `/api/**` | Implicit tenant filter from JWT |
| `POST /api/tenants` | PLATFORM_ADMIN — create tenant |
| `GET /api/tenants` | PLATFORM_ADMIN — list |
| `PUT /api/tenants/{id}` | PLATFORM_ADMIN — update/deactivate |
| `POST /api/tenants/{id}/admin` | PLATFORM_ADMIN — create/reset first ADMIN for that tenant |
| `/api/users` | ADMIN — only users of **own** tenant |
| IDs in URLs | Resolve entity then **verify tenantId matches**; else 404 (do not leak existence) |

Never accept `tenantId` from the request body for normal creates; server sets it from the JWT.

## 8. UI Impact

| Screen | Who |
|--------|-----|
| Login | Fields: Username, Password (tenant inferred) |
| Show tenant name in header after login | All tenant users |
| **Tenants** admin (list/create) | PLATFORM_ADMIN only |
| All existing center screens | Unchanged UX; data already scoped |

PLATFORM_ADMIN landing: Tenants list (not fee sheet).

## 9. Seed Data

On empty DB:

| Item | Value |
|------|--------|
| Platform user | username `platform` / password `platform123` / role PLATFORM_ADMIN |
| Demo tenant | code `demo`, name `Demo Tuition Center` |
| Demo ORG_ADMIN | tenant `demo`, username `admin` / password `admin123` |

Document in README; change passwords outside local demos.

## 10. Enforcement Checklist (implementation)

1. Base entity or aspect: `tenantId` required on tenant-owned entities  
2. Repository queries always include `tenantId`  
3. `@PreAuthorize` / filters for PLATFORM_ADMIN vs tenant roles  
4. Integration tests: user in tenant A cannot GET tenant B’s student by id (404)  
5. No “select all tenants” in ordinary list endpoints  

## 11. Explicitly Out of Multi-Tenant v2

- Per-tenant billing / subscriptions  
- Custom domains / subdomains (use `tenantCode` on login instead)  
- Tenant self-signup without PLATFORM_ADMIN  
- Moving data between tenants  
- Platform user “impersonate tenant” (can add later)
