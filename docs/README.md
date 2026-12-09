# TuitionDesk — Design Docs (v2 Review)

These documents define the **restructure** of TuitionDesk before implementation. Review them first; implementation follows after sign-off.

| # | Document | Summary |
|---|----------|---------|
| 01 | [Product Requirements](01-PRODUCT_REQUIREMENTS.md) | Goals, roles, functional requirements |
| 02 | [Domain Model](02-DOMAIN_MODEL.md) | Tenant + Class → Subject → Batch, fees, salaries |
| 03 | [UI Flows](03-UI_FLOWS.md) | Screens, payment/salary sheets, navigation by role |
| 04 | [API Design](04-API_DESIGN.md) | REST endpoints and sheet contracts |
| 05 | [Auth, Roles & Permissions](05-AUTH_RBAC.md) | 3 roles: PLATFORM_ADMIN, ORG_ADMIN, STAFF; designations for Staff |
| 06 | [Restructure Plan](06-RESTRUCTURE_PLAN.md) | Phased build plan and review checklist |
| 07 | [Future Backlog](07-FUTURE_BACKLOG.md) | Post-v2 ideas (attendance, per-staff permission overrides, etc.) |
| 08 | [Multi-Tenant](08-MULTI_TENANT.md) | **In v2** — isolation, login, PLATFORM_ADMIN |
| 09 | [Tenant Entitlements](09-TENANT_ENTITLEMENTS.md) | Modules + **designations** for Staff permissions (implemented) |

### Locked decisions

1. **Multi-tenant from day one** — shared DB, `tenantId` on business rows; login with **username + password** (globally unique usernames; tenant inferred).
2. **Class** = academic grade; **Batch** = timed group under Class + **Subject**, optional Teacher; students enroll in batches.
3. **Course fee** on student; **salary** on staff (`monthlySalary` on STAFF accounts; common `MODULE_SALARY`).
4. System roles only: **PLATFORM_ADMIN** | **ORG_ADMIN** (one per org) | **STAFF**. Faculty are Staff with a designation (e.g. Teacher). Permissions come from **tenant designations** — see [05-AUTH_RBAC.md](05-AUTH_RBAC.md) and [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md).
5. Platform Admin entitles **modules**; Org Admin gets full entitled access automatically, then maps features onto designations for Staff.
6. **Sheet UI** for monthly student payments and staff salaries; history from list screens.
7. **Simple monthly summary** per tenant.
8. **Class attendance** remains future-only ([07-FUTURE_BACKLOG.md](07-FUTURE_BACKLOG.md)).
