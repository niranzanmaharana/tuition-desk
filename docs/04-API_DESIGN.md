# API Design — TuitionDesk v2

Base URL: `http://localhost:8080/api`  
Auth: `Authorization: Bearer <jwt>` on all routes except login (and optionally health).  
**Tenant:** JWT carries `tenantId`; all tenant business APIs filter by it. Do not accept `tenantId` from the client body on normal creates. See [08-MULTI_TENANT.md](08-MULTI_TENANT.md).

## 1. Auth

| Method | Path | Roles | Description |
|--------|------|-------|-------------|
| POST | `/auth/login` | Public | `{ username, password }` → `{ token, username, role, fullName, tenantId, tenantCode, tenantName, hasPhoto, photoUrl }` |
| GET | `/auth/me` | Authenticated | Current user + tenant profile |
| PUT | `/auth/profile` | Authenticated | Update own first/last name |
| POST | `/auth/profile/photo` | Authenticated | Upload/replace own profile photo (`multipart/form-data` file) |
| DELETE | `/auth/profile/photo` | Authenticated | Remove own profile photo |

Usernames are globally unique; tenant is inferred from the authenticated user.

## 2. Tenants (PLATFORM_ADMIN)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/tenants` | List tenants |
| POST | `/tenants` | Create `{ name, code }` |
| PUT | `/tenants/{id}` | Update name/status |
| POST | `/tenants/{id}/admin` | Create or reset tenant ADMIN `{ username, password, fullName }` |

## 3. Users (tenant ADMIN)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users` | List users **in own tenant only** |
| POST | `/users` | Create `{ username, password, fullName, role }` (tenant roles only) |
| PUT | `/users/{id}` | Update role, fullName, status (same tenant) |
| PUT | `/users/{id}/password` | Reset password |
| DELETE | `/users/{id}` | Soft-deactivate |

## 4. Classes / Subjects / Batches

All scoped to JWT tenant.

### Classes — `/classes`
- `GET /` — list (optional `?status=ACTIVE`)
- `GET /{id}`
- `POST /` — REGISTRAR, ADMIN
- `PUT /{id}`
- `DELETE /{id}` — soft deactivate

### Subjects — `/subjects`
- Same pattern as classes

### Batches — `/batches`
- `GET /` — optional filters `classId`, `subjectId`, `teacherId`
- `GET /{id}`
- `POST /` — `{ name, classId, subjectId, teacherId?, schedule }`
- `PUT /{id}`
- `DELETE /{id}` — soft deactivate

## 5. Students — `/students`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/` | List (include fee, batch summary) |
| GET | `/active` | Active only |
| GET | `/{id}` | Detail + enrollments |
| POST | `/` | Create with `monthlyCourseFee`, `batchIds[]` |
| PUT | `/{id}` | Update profile, fee, batchIds |
| DELETE | `/{id}` | Soft deactivate |
| GET | `/{id}/payments` | Payment history |

**Student DTO (create/update):**
```json
{
  "fullName": "Anita Sharma",
  "dateOfBirth": "2010-05-15",
  "gender": "FEMALE",
  "parentName": "Ramesh Sharma",
  "contactNumber": "9876543210",
  "email": "parent@example.com",
  "address": "...",
  "monthlyCourseFee": 2000.00,
  "batchIds": [1, 3],
  "status": "ACTIVE"
}
```

## 6. Teachers — `/teachers`

Tenant-scoped. Write: ORG_ADMIN, MANAGER. Read: ORG_ADMIN, MANAGER, REGISTRAR.

| Method | Path | Description |
|--------|------|-------------|
| GET | `/?page=` | Paginated search (`name`, `joinedFrom`, `joinedTo`, `includeInactive`) |
| GET | `/` | Full list |
| GET | `/active` | Active only |
| GET | `/{id}` | Detail |
| POST | `/` | Create with required `monthlySalary` (≥ 0) |
| PUT | `/{id}` | Update |
| DELETE | `/{id}` | Soft deactivate |
| GET | `/{id}/salaries` | Salary history |

## 6b. Salary payments — `/salaries`

Tenant-scoped. All tenant staff may record and view (same as fees).

| Method | Path | Description |
|--------|------|-------------|
| POST | `/` | Record salary; months auto-allocated from join date (fee-style) |
| GET | `/allocation/{teacherId}` | Open month / remaining / preview for amount |
| GET | `/?page=` | Paginated search (`teacherName`, `referenceNumber`, `paymentMonth`, `paidFrom`, `paidTo`) |
| GET | `/` | Full list |
| GET | `/teacher/{teacherId}` | Teacher salary history |
| GET | `/{id}` | Detail |
| DELETE | `/{id}` | Remove newest receipt of latest month only |

**Create body:** `{ teacherId, amountPaid, paymentMethod?, referenceNumber?, notes? }`  
Payment month(s) are assigned automatically starting from the teacher's join date. Partial amounts top up the open month first and may spill into later months. Methods: `CASH` / `ONLINE` / `BANK_TRANSFER`.

**Year sheet:** `GET /reports/salary-sheet?year=` — active teachers × 12 months with paid/partial/pending/NA cells (same shape as `/reports/payment-sheet`).

## 7. Fee payments — `/fees`

| Method | Path | Roles | Description |
|--------|------|-------|-------------|
| GET | `/` | FINANCE, ADMIN, REPORTS | Optional filters |
| GET | `/sheet?month=YYYY-MM` | FINANCE, ADMIN | Sheet rows for month |
| POST | `/sheet` | FINANCE, ADMIN | Bulk upsert sheet |
| GET | `/student/{studentId}` | | History |
| POST | `/` | | Single create (optional) |
| DELETE | `/{id}` | FINANCE, ADMIN | Remove payment |

**Sheet GET response item:**
```json
{
  "studentId": 1,
  "studentName": "Anita Sharma",
  "batchSummary": "G10 Math Eve",
  "expectedAmount": 2000.00,
  "paid": true,
  "paymentId": 12,
  "amountPaid": 2000.00,
  "paymentMethod": "CASH",
  "notes": null
}
```

**Sheet POST body:**
```json
{
  "paymentMonth": "2026-11",
  "paymentDate": "2026-11-28",
  "rows": [
    {
      "studentId": 1,
      "paid": true,
      "amountPaid": 2000.00,
      "paymentMethod": "CASH",
      "notes": null
    },
    {
      "studentId": 2,
      "paid": false
    }
  ]
}
```

Rules: `paid: true` creates/updates; `paid: false` deletes existing payment for that month if present.

## 8. Salary payments — `/salaries`

Mirror of fees with `teacherId`, `/sheet`, bulk upsert, history under teacher (tenant-scoped).

## 9. Summary — `/reports/monthly-summary`

`GET /reports/monthly-summary?month=YYYY-MM`

```json
{
  "month": "2026-11",
  "totalFeesCollected": 45000.00,
  "totalSalariesPaid": 28000.00,
  "net": 17000.00,
  "studentsPaid": 18,
  "studentsUnpaid": 4,
  "teachersPaid": 3,
  "teachersUnpaid": 1
}
```

Accessible to ADMIN, FINANCE, REPORTS, REGISTRAR (read). Current tenant only.

## 10. Authorization Matrix (API)

| Resource | PLATFORM_ADMIN | ADMIN | REGISTRAR | FINANCE | REPORTS |
|----------|----------------|-------|-----------|---------|---------|
| Tenants | ✓ | | | | |
| Masters CRUD | | ✓ | ✓ | | |
| Students/Teachers write | | ✓ | ✓ | | |
| Students/Teachers read | | ✓ | ✓ | ✓ | ✓ |
| Fee/Salary sheet write | | ✓ | | ✓ | |
| History read | | ✓ | ✓ | ✓ | ✓ |
| Summary | | ✓ | ✓ | ✓ | ✓ |
| Users (own tenant) | | ✓ | | | |

Wrong-tenant resource id → **404** (not 403), to avoid leaking existence.

## 11. Error Conventions

- `401` unauthenticated
- `403` forbidden for role
- `404` not found (including wrong tenant)
- `409` duplicate payment/salary for month or unique name conflict
- `400` validation errors with field messages
