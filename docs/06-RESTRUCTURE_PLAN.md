# Restructure & Implementation Plan — TuitionDesk v2

## 1. Current State

| Area | Today |
|------|-------|
| Stack | Angular 18 + Spring Boot 4.1 + MySQL |
| Modules | Students, Fee payments (single form), Reports (2 views) |
| Missing | Multi-tenant, Teachers, Classes, Subjects, Batches, salaries, sheet UI, auth/RBAC, course fee on student |
| Docs | Root [MODULES_DOCUMENTATION.md](../MODULES_DOCUMENTATION.md) indexes v2 docs |

Key code today:

- Backend entities: `Student`, `FeePayment` (no tenant)
- Frontend routes: students, fees, reports in [app.routes.ts](../tuition-desk-ui/src/app/app.routes.ts)

## 2. Target State

Multi-tenant tuition ops app:

1. **Tenant** isolation (`tenantId` + login with tenant code) — [08-MULTI_TENANT.md](08-MULTI_TENANT.md)
2. Masters: Class → Subject → Batch (+ optional Teacher on Batch)
3. Students with `monthlyCourseFee` + enrollments
4. Teachers with `monthlySalary`
5. Fee sheet + Salary sheet (month grids)
6. History from student/teacher lists
7. Monthly summary (per tenant)
8. JWT login with PLATFORM_ADMIN / ORG_ADMIN / MANAGER / REGISTRAR (see 05-AUTH_RBAC.md)

## 3. Implementation Phases

### Phase 0 — Documentation ✅

- Product requirements, domain, UI, API, auth, multi-tenant, backlog, this plan

### Phase 1 — Backend: Tenant + domain

1. `Tenant` entity; `tenantId` on all business entities (`TuitionClass`, `Subject`, `Batch`, `Enrollment`, `Student`, `Teacher`, `FeePayment`, `SalaryPayment`, `User`)
2. Evolve `Student` with `monthlyCourseFee`
3. Repositories always filter by tenant
4. Masters, teachers, enrollments, fee/salary sheet APIs, monthly summary
5. Unique constraints per tenant; payment month uniqueness

### Phase 2 — Auth, RBAC & tenant login

1. Spring Security + JWT (claims: role, tenantId)
2. Login with `tenantCode` + username + password
3. PLATFORM_ADMIN tenant APIs; seed platform user + demo tenant + demo admin
4. Wrong-tenant id → 404

### Phase 3 — Frontend: auth, tenants, masters

1. Login with tenant code; interceptor; guards
2. PLATFORM_ADMIN Tenants screens
3. Header tenant name; role-filtered nav
4. Class / Subject / Batch CRUD

### Phase 4 — Students & Teachers

1. Student form: fee + batch multi-select; edit + history
2. Teacher CRUD + history

### Phase 5 — Sheets & summary

1. Fee sheet + Salary sheet
2. Monthly summary replaces heavy reports dashboard

### Phase 6 — Polish

1. Validation, loading states
2. README: platform + demo credentials; isolation note
3. Manual test: two tenants, cross-tenant 404, roles × flows

## 4. Suggested Route Map (frontend)

| Path | Component | Roles |
|------|-----------|-------|
| `/login` | Login (tenant code + user) | Public |
| `/tenants` | Tenant admin | PLATFORM_ADMIN |
| `/summary` | Monthly summary | Tenant authenticated |
| `/classes` … `/subjects` … `/batches` | Masters | ADMIN, REGISTRAR |
| `/students` … | Students | Tenant roles (write: ADMIN, REGISTRAR) |
| `/teachers` … | Teachers | Same pattern |
| `/fee-sheet` / `/salary-sheet` | Sheets | ADMIN, FINANCE |
| `/users` | User admin | ADMIN |

## 5. Risk & Defaults

| Topic | Decision |
|-------|----------|
| Tenancy | Shared DB, `tenantId` column, JWT context |
| Login | `tenantCode` + username + password |
| Subject modeling | Subject master per tenant; Batch requires Class + Subject |
| Fee / salary | On Student / Teacher |
| DB | H2 mem for v2 demo; data resets on restart |
| Package naming | `TuitionClass` → table `tuition_class` |

## 6. Review Checklist (before coding Phases 1+)

- [ ] Multi-tenant model accepted ([08-MULTI_TENANT.md](08-MULTI_TENANT.md))
- [ ] Class / Subject / Batch model accepted
- [ ] Roles including PLATFORM_ADMIN accepted
- [ ] Sheet UX accepted
- [ ] Fee on student / salary on teacher accepted
- [ ] H2 in-memory acceptable for now
- [ ] Seed credentials acceptable for local use

## 7. Document Index

| Doc | Contents |
|-----|----------|
| [01-PRODUCT_REQUIREMENTS.md](01-PRODUCT_REQUIREMENTS.md) | Goals, FRs, non-goals |
| [02-DOMAIN_MODEL.md](02-DOMAIN_MODEL.md) | Entities, tenant, subjects, ER |
| [03-UI_FLOWS.md](03-UI_FLOWS.md) | Screens, sheet UX, journeys |
| [04-API_DESIGN.md](04-API_DESIGN.md) | Endpoints & contracts |
| [05-AUTH_RBAC.md](05-AUTH_RBAC.md) | JWT, roles, seed users |
| [06-RESTRUCTURE_PLAN.md](06-RESTRUCTURE_PLAN.md) | Phased implementation (this file) |
| [07-FUTURE_BACKLOG.md](07-FUTURE_BACKLOG.md) | Attendance and other post-v2 ideas |
| [08-MULTI_TENANT.md](08-MULTI_TENANT.md) | **In-scope** multi-tenancy design |
