# Domain Model — TuitionDesk v2

## 1. How Subjects Fit (Class → Batch)

**Decision (locked):**

- **Class** = academic grade/level (e.g. Grade 10).
- **Subject** = taught topic (e.g. Mathematics), master list **per tenant**.
- **Batch** = a timed teaching group under one Class + one Subject, optionally with one Teacher.
- **Student** enrolls in one or more Batches (and thus studies those subjects for those grades/schedules).
- **Course fee** stays on the Student (set at registration), not derived from subjects.
- **Tenant** owns all of the above — see [08-MULTI_TENANT.md](08-MULTI_TENANT.md).

```mermaid
erDiagram
    Tenant ||--o{ TuitionClass : owns
    Tenant ||--o{ Subject : owns
    Tenant ||--o{ Batch : owns
    Tenant ||--o{ Student : owns
    Tenant ||--o{ User : owns
    Tenant ||--o{ Designation : owns
    TuitionClass ||--o{ Batch : has
    Subject ||--o{ Batch : taught_in
    Student ||--o{ Enrollment : has
    Batch ||--o{ Enrollment : includes
    Student ||--o{ FeePayment : pays
    User ||--o{ SalaryPayment : "STAFF receives"
    Designation ||--o{ User : "templates STAFF"
    Designation ||--o{ DesignationFeature : has

    Tenant {
        Long id
        String name
        String code
        String status
    }
    TuitionClass {
        Long id
        Long tenantId
        String name
        String status
    }
    Subject {
        Long id
        Long tenantId
        String name
        String status
    }
    Batch {
        Long id
        Long tenantId
        String name
        String schedule
        String status
    }
    Student {
        Long id
        Long tenantId
        String fullName
        BigDecimal monthlyCourseFee
        String status
    }
    Designation {
        Long id
        Long tenantId
        String name
        String status
    }
    DesignationFeature {
        Long designationId
        Long featureId
        String access
    }
    User {
        Long id
        Long tenantId
        String username
        String role
        Long designationId
        BigDecimal monthlySalary
        LocalDate joinDate
    }
    FeePayment {
        Long id
        Long tenantId
        String paymentMonth
        BigDecimal amountPaid
    }
    SalaryPayment {
        Long id
        Long tenantId
        String paymentMonth
        BigDecimal amountPaid
    }
```

## 2. Entities

### 2.0 Tenant

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| name | String | Display name |
| code | String | Globally unique login slug |
| status | String | ACTIVE / INACTIVE |
| createdDate | LocalDateTime | |

### 2.1 TuitionClass (table `tuition_class`)

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK → Tenant | Required |
| name | String | Unique per tenant, e.g. `Grade 10` |
| description | String | Optional |
| status | String | ACTIVE / INACTIVE |

### 2.2 Subject

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK | Required |
| name | String | Unique per tenant |
| description | String | Optional |
| status | String | ACTIVE / INACTIVE |

### 2.3 Batch

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK | Required |
| name | String | e.g. `G10 Math Evening` |
| classId | FK → TuitionClass | Required; same tenant |
| subjectId | FK → Subject | Required; same tenant |
| teacherId | FK → Teacher | Optional; same tenant |
| schedule | String | e.g. `Mon/Wed 18:00–19:00` |
| status | String | ACTIVE / INACTIVE |

### 2.4 Enrollment (Student ↔ Batch)

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK | Required (denormalized for easy filtering) |
| studentId | FK | Required |
| batchId | FK | Required |
| enrolledDate | LocalDate | Default today |
| status | String | ACTIVE / INACTIVE |

Unique: `(studentId, batchId)` (both already tenant-scoped).

### 2.5 Student (evolved)

| Field | Change |
|-------|--------|
| tenantId | **New** required FK |
| monthlyCourseFee | **New** BigDecimal, required |
| classGrade | **Deprecated** — migrate to batches |
| enrollments | Via Enrollment |

### 2.6 Teacher (retired)

Faculty are **STAFF** `UserAccount` rows (often with a designation named Teacher). Profile fields (`contactNumber`, `email`, `address`, `joinDate`, `qualification`, `monthlySalary`) live on the user. There is no separate Teacher entity in the product model.

### 2.7 FeePayment (evolved)

Keep existing shape; add `tenantId`. Amount typically defaults from `student.monthlyCourseFee`.

Unique business key: `(studentId, paymentMonth)`.

### 2.8 SalaryPayment

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK | Required |
| staffUserId | FK → UserAccount (STAFF) | Required |
| amountPaid | BigDecimal | Required |
| paymentDate | LocalDate | Required |
| paymentMonth | String | YYYY-MM |
| paymentMethod | String | CASH / ONLINE / BANK_TRANSFER |
| referenceNumber | String | Optional |
| notes | String | Optional |
| createdDate | LocalDateTime | |

Allocation: months are filled sequentially from staff `joinDate` (fee-style); multiple receipts may exist for a partially paid month. Common to all payable staff under `MODULE_SALARY`.

### 2.9 User & Role (auth)

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK | **Null** only for PLATFORM_ADMIN |
| username | String | Globally unique |
| passwordHash | String | BCrypt |
| fullName | String | |
| role | Enum | **Only** PLATFORM_ADMIN, ORG_ADMIN, STAFF (see [05-AUTH_RBAC.md](05-AUTH_RBAC.md)) |
| designationId | FK → Designation | Required for STAFF when Staff module is in use; null for Org Admin / Platform Admin |
| contactNumber / email / address | String | Staff profile |
| joinDate | LocalDate | Staff employment start |
| qualification | String | Optional |
| monthlySalary | BigDecimal | Optional; &gt; 0 required to appear on salary sheet |
| status | String | ACTIVE / INACTIVE |
| createdDate | LocalDateTime | |

### 2.10 Designation (Staff permission template)

Tenant-local named template of feature grants for **STAFF** logins. Not a system role. Org Admin may create a designation named Teacher for faculty. Invisible to other organizations. Details: [09-TENANT_ENTITLEMENTS.md](09-TENANT_ENTITLEMENTS.md).

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK |
| tenantId | FK | Owning institute |
| name | String | Unique per tenant (e.g. Registrar, Manager, Front Desk) |
| description | String | Optional |
| status | String | ACTIVE / INACTIVE |

**DesignationFeature:** `(designationId, featureId)` unique; `access` = READ or WRITE. Copied into `staff_feature` when a Staff user is assigned or the designation is updated.

## 3. Status Conventions

- Soft deactivate preferred for Tenants, Students, Classes, Subjects, Batches, Users, Designations.
- Hard delete only when no dependent history (or forbid delete when FeePayment/SalaryPayment exists).
- Inactive tenant blocks login for its users.

## 4. Migration Notes from v1

| v1 | v2 |
|----|----|
| Single implied center | Explicit Tenant + tenantId everywhere |
| Student.classGrade string | Prefer Enrollment → Batch → Class |
| FeePayment only | FeePayment + SalaryPayment |
| No auth | User + Role + JWT + tenant claim |
| Reports: payment-status + monthly-collection | Single monthly summary (fees + salaries) per tenant |
| One-by-one fee form | Sheet UI primary |
