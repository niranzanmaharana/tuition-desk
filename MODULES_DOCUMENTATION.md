# TuitionDesk — Modules Documentation

> **v2 restructure (review first):** The authoritative design for the next version lives in [`docs/`](docs/README.md).
>
> Start here: [docs/README.md](docs/README.md)

## Current shipped modules (v1)

The running app today still implements a narrower scope:

| Module | Status |
|--------|--------|
| Student registration | Implemented |
| Monthly fee payments (one-by-one form) | Implemented |
| Reports (payment status + monthly collection) | Partially implemented |
| Teachers / Classes / Subjects / Batches | Not implemented |
| Multi-tenant / Salary sheets / Auth | Not implemented (designed in `docs/`) |

## v2 target modules

See:

- [Product Requirements](docs/01-PRODUCT_REQUIREMENTS.md)
- [Domain Model](docs/02-DOMAIN_MODEL.md) — how **Subjects** fit under Class → Batch
- [UI Flows](docs/03-UI_FLOWS.md)
- [API Design](docs/04-API_DESIGN.md)
- [Auth & RBAC](docs/05-AUTH_RBAC.md)
- [Restructure Plan](docs/06-RESTRUCTURE_PLAN.md)

Legacy detailed v1 notes (entities, old API sketches, old phases) are superseded by the docs above for all new work.
