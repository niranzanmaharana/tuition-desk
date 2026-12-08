# Tenant Entitlements (Modules & Features)

**Status:** Implemented (module-level Platform Admin packaging)  
**Purpose:** Let **PLATFORM_ADMIN** enable/disable product **modules / main packages** per tenant. **ORG_ADMIN** then assigns entitled features to each **STAFF** user (READ/WRITE).  
**Roles:** See [05-AUTH_RBAC.md](05-AUTH_RBAC.md) — only `PLATFORM_ADMIN`, `ORG_ADMIN`, `STAFF`.

---

## 1. Goals

- Package TuitionDesk as **Always on + Core + Add-ons** per institute
- Platform Admin toggles **modules only** (what the institute has purchased)
- Org Admin has full use of everything entitled to the tenant
- Org Admin creates Staff and assigns permissions **only from the tenant’s entitled features**
- Prefer a **catalog + per-tenant module grant + per-staff feature grant** model

## 2. Non-goals

- Platform Admin fine-tuning individual sub-features inside a module
- Tenant self-serve billing / checkout
- Usage metering
- Multiple Org Admins per tenant
- Predefined Manager / Registrar roles

## 3. Access model (two layers)

```mermaid
flowchart TD
  catalog[Module and feature catalog]
  platform[PLATFORM_ADMIN] -->|tenant_module only| tenant[Tenant module entitlements]
  catalog --> platform
  tenant --> orgAdmin[ORG_ADMIN full entitled access]
  orgAdmin -->|staff_feature READ or WRITE| staff[STAFF users]
```

| Layer | Table(s) | Who sets | Effect |
|-------|----------|----------|--------|
| Catalog | `entitlement_module`, `entitlement_feature` | Product / seed | What exists in the product |
| Tenant entitlement | `tenant_module` | `PLATFORM_ADMIN` | Which packages this org may use |
| Staff permission | `staff_feature` | `ORG_ADMIN` | What each Staff user may use |

**Rule:** When a module is enabled, **all active features** under that module are entitled for the tenant. Platform Admin does **not** toggle sub-features. Org Admin decides Staff access.

**Resolution for a Staff user on feature F:**

1. Parent module must be enabled for the tenant  
2. A `staff_feature` row must exist for that user + F  
3. `access` is `READ` or `WRITE` (`WRITE` implies read)

**Resolution for Org Admin on feature F:**

1. Parent module enabled → Org Admin has **full access** to every entitled feature in that module (no `staff_feature` rows needed)

**Platform Admin:** platform APIs only — cannot use tenant business features.

---

## 4. Packaging overview

| Tier | Includes | Default |
|------|----------|---------|
| **Always on** | Profile & basics (`MODULE_INSTITUTE`); Academic (`MODULE_ACADEMIC`) | Locked on |
| **Core** | Student (`MODULE_STUDENT`); Activity logs (`MODULE_ACTIVITY`) | Enabled |
| **Add-on: Teacher** | Teachers, salaries, salary reports | Off |
| **Add-on: Staff** | Staff users, permission grants | Off |
| **Add-on: Bulk upload** | Student / teacher bulk import | Off |
| **Add-on: Export** | Grid export to Excel / PDF | Off |
| **Add-on: Image upload** | Photos and institute logo | Off |

Future (catalog inactive): Attendance, Notifications, Examination.

**Org Admin:** always has full access to every module/feature Platform Admin has entitled for the tenant. Staff access is assigned separately (including own vs org activity logs).

**Module dependencies (API):**

| Module | Requires |
|--------|----------|
| Student | Academic |
| Teacher | Academic |

---

## 5. Catalog: modules and features

Stable codes — see `FeatureCodes.java`. Features exist for **Org Admin → Staff** grants and runtime checks; they are not Platform Admin toggles.

### 5.1 Always on

#### `MODULE_INSTITUTE` — Profile & basics

| Feature code | Name | Notes |
|--------------|------|-------|
| `FEATURE_INSTITUTE_PROFILE` | Institute profile update | Org Admin only |
| `FEATURE_OWN_PROFILE` | Update profile | All users |
| `FEATURE_CHANGE_PASSWORD` | Change password | All users |
| `FEATURE_DASHBOARD` | Dashboard | Assignable to Staff |

#### `MODULE_ACADEMIC` — Academic

| Feature code | Name |
|--------------|------|
| `FEATURE_SUBJECTS` | Subjects |
| `FEATURE_COURSES` | Courses |
| `FEATURE_BATCHES` | Batches |

### 5.2 Core

#### `MODULE_STUDENT` — Student

| Feature code | Name |
|--------------|------|
| `FEATURE_STUDENT_REGISTER` | Student registration |
| `FEATURE_STUDENT_EDIT` | Student edit / delete |
| `FEATURE_ENROLLMENT` | Student enrollment |
| `FEATURE_ENROLLMENT_BULK` | Student bulk enrollment |
| `FEATURE_FEE_RECORD` | Payment recording |
| `FEATURE_FEE_RECEIPT` | Payment receipt download |
| `FEATURE_FEE_EDIT` | Payment edit / delete |
| `FEATURE_FEE_SHEET` | Payment report (sheet) |
| `FEATURE_FEE_COLLECTION_REPORT` | Payment report (collection) |

#### `MODULE_ACTIVITY` — Activity logs

| Feature code | Name | Notes |
|--------------|------|-------|
| `FEATURE_ACTIVITY_OWN` | Own activity logs | Staff: READ |
| `FEATURE_ACTIVITY_ORG` | Organization activity logs | Staff: READ; Org Admin always has both when module entitled |

### 5.3 Add-ons

#### `MODULE_TEACHER`

| Feature code | Name |
|--------------|------|
| `FEATURE_TEACHER_CRUD` | Teacher |
| `FEATURE_TEACHER_BATCH_ASSIGN` | Teacher batch assignment |
| `FEATURE_SALARY_RECORD` | Salary recording |
| `FEATURE_SALARY_EDIT` | Salary payment edit / delete |
| `FEATURE_SALARY_SHEET` | Salary report |

#### `MODULE_STAFF`

| Feature code | Name | Notes |
|--------------|------|-------|
| `FEATURE_STAFF_USERS` | Staff | Org Admin only |
| `FEATURE_STAFF_PERMISSIONS` | Staff permissions | Org Admin only |
| `FEATURE_STAFF_EXTRA_SEATS` | Extra seats | Optional seat packaging |

#### `MODULE_BULK_UPLOAD`

| Feature code | Name |
|--------------|------|
| `FEATURE_STUDENT_BULK_UPLOAD` | Student bulk upload |
| `FEATURE_TEACHER_BULK_UPLOAD` | Teacher bulk upload |

#### `MODULE_EXPORT`

| Feature code | Name |
|--------------|------|
| `FEATURE_EXPORT` | Export to Excel / PDF |

#### `MODULE_IMAGE_UPLOAD`

| Feature code | Name |
|--------------|------|
| `FEATURE_STUDENT_PHOTO` | Student picture |
| `FEATURE_TEACHER_PHOTO` | Teacher picture |
| `FEATURE_INSTITUTE_LOGO` | Institute logo |
| `FEATURE_OWN_PHOTO` | Profile picture |
| `FEATURE_STAFF_PHOTO` | Staff picture |

---

## 6. Tables

### 6.1 `entitlement_module` / `entitlement_feature`

Catalog rows. Features have `assignable_to_staff`, `supports_read` / `supports_write`.  
`platform_configurable` on features is **false** (Platform Admin never toggles them).

### 6.2 `tenant_module`

Per-tenant package enable. Unique `(tenant_id, module_id)`.

**Resolution:** module on (or always-on) → every active feature in that module is entitled.

### 6.3 `staff_feature`

| Column | Notes |
|--------|-------|
| `tenant_id`, `user_id`, `feature_id` | Scoped grant |
| `access` | `READ` or `WRITE` |

---

## 7. Defaults on tenant create

1. Always-on modules (Profile & basics, Academic)  
2. Core modules with `default_enabled` (Student)  
3. Add-ons off until Platform Admin enables them  
4. One Org Admin; no Staff until created  

---

## 8. UX

### Platform Admin — institute edit → Module access

Sections: **Always on** · **Core** · **Add-ons**

- Module / package switches only  
- No sub-feature checkboxes  

### Org Admin — Staff permissions

1. Requires Staff module entitled  
2. Lists features from entitled modules with `assignable_to_staff`  
3. Per feature: off / READ / WRITE  

### Frontend gating

- `/api/auth/me` → `entitledFeatures` + `featureAccess`  
- UI: `hasFeature` / `canWriteFeature`  

---

## 9. Enforcement

1. Feature entitled iff parent module is enabled (or always-on)  
2. `ORG_ADMIN` → allow if entitled  
3. `STAFF` → entitled **and** `staff_feature` grant  
4. `PLATFORM_ADMIN` → platform APIs only  
5. Errors use feature **display names** via toast  

---

## 10. Decisions locked

1. Platform Admin configures **modules / main packages only**.  
2. Enabling a module entitles **all** of its active features.  
3. Org Admin assigns Staff **READ vs WRITE** per feature.  
4. Bulk upload, Export, and Image upload are top-level packages.  
5. Attendance / Notification / Examination stay inactive until specified.
