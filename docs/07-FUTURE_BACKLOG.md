# Future Backlog (Post-v2)

Record ideas **now**, implement **later**. These are **not** in v2 scope.

**Note:** **Multi-tenancy is in v2** — see [08-MULTI_TENANT.md](08-MULTI_TENANT.md). Do not treat it as deferred.

## 1. Attendance (daily / session presence)

**Intent:** Mark which students attended which batch sessions (or days), separate from fee collection.

**Important distinction from v2:**
- v2 **payment/salary sheet** looks like an attendance grid but records **money**, not presence
- Do **not** overload `FeePayment` or the fee-sheet UI for class attendance

**Likely later shape:**
- Mark by `batchId + date` (tenant-scoped)
- `AttendanceRecord`: student, batch/session, status (PRESENT / ABSENT / LATE), markedBy, markedAt
- UI: batch attendance sheet by date; absence reports
- Optional later: link fee discounts to attendance

**v2 design notes:**
- Enrollment (Student ↔ Batch) is the join point; both already carry tenant via parents
- Keep UI naming: “Fee sheet” / “Salary sheet”, not “Attendance”

## 2. Other deferred ideas

| Idea | Notes |
|------|--------|
| Per-staff permission overrides | After designations ship: allow rare exceptions on top of a designation without forking a whole new template. Designation remains default source of truth — see [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md). |
| SMS / email reminders | Fee due, salary paid |
| PDF / Excel export | Summary and history |
| Online payment gateways | Receipts still needed offline |
| Partial / installment payments | Multiple receipts per student-month |
| File-based or PostgreSQL persistence | Replace H2 in-memory for real use |
| Refresh tokens / password reset email | Auth hardening |
| Multi-role per user | One system role per user; use designations for Staff capability sets |
| Tenant billing / self-signup / custom domains | Beyond row-level tenancy in [08-MULTI_TENANT.md](08-MULTI_TENANT.md) |
| Platform impersonate-tenant | Convenience for support |

## 3. Rule

- **Now:** Keep this backlog updated when new ideas appear.
- **Later:** Promote an item to a versioned PRD before coding.
- **Never:** Sneak attendance into v2 without an explicit scope change.
