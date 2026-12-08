# TuitionDesk — Design Docs (v2 Review)

These documents define the **restructure** of TuitionDesk before implementation. Review them first; implementation follows after sign-off.

| # | Document | Summary |
|---|----------|---------|
| 01 | [Product Requirements](01-PRODUCT_REQUIREMENTS.md) | Goals, roles, functional requirements |
| 02 | [Domain Model](02-DOMAIN_MODEL.md) | Tenant + Class → Subject → Batch, fees, salaries |
| 03 | [UI Flows](03-UI_FLOWS.md) | Screens, payment/salary sheets, navigation by role |
| 04 | [API Design](04-API_DESIGN.md) | REST endpoints and sheet contracts |
| 05 | [Auth, Roles & Permissions](05-AUTH_RBAC.md) | **Canonical** — JWT, predefined roles & permission matrix |
| 06 | [Restructure Plan](06-RESTRUCTURE_PLAN.md) | Phased build plan and review checklist |
| 07 | [Future Backlog](07-FUTURE_BACKLOG.md) | Post-v2 ideas (attendance, etc.) |
| 08 | [Multi-Tenant](08-MULTI_TENANT.md) | **In v2** — isolation, login, PLATFORM_ADMIN |

### Locked decisions

1. **Multi-tenant from day one** — shared DB, `tenantId` on business rows; login with **username + password** (globally unique usernames; tenant inferred).
2. **Class** = academic grade; **Batch** = timed group under Class + **Subject**, optional Teacher; students enroll in batches.
3. **Course fee** on student; **salary** on teacher.
4. Roles (predefined, same for every institute): **PLATFORM_ADMIN** | **ORG_ADMIN** | **MANAGER** | **REGISTRAR** — see [05-AUTH_RBAC.md](05-AUTH_RBAC.md).
5. **Sheet UI** for monthly student payments and teacher salaries; history from list screens.
6. **Simple monthly summary** per tenant.
7. **Class attendance** remains future-only ([07-FUTURE_BACKLOG.md](07-FUTURE_BACKLOG.md)).
