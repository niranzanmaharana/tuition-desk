# Tenant Entitlements (Modules & Features)

**Status:** Module-level Platform Admin packaging and **tenant designations** for Staff permissions are **implemented**.  
**Purpose:** Let **PLATFORM_ADMIN** enable/disable product **modules / main packages** per tenant. **ORG_ADMIN** gets full access to everything entitled, defines **designations** (permission templates), and assigns a designation to each **STAFF** user.  
**Roles:** See [05-AUTH_RBAC.md](05-AUTH_RBAC.md) — only `PLATFORM_ADMIN`, `ORG_ADMIN`, `STAFF`.

---

## 1. Goals

- Package TuitionDesk as **Always on + Core + Add-ons** per institute
- Platform Admin toggles **modules only** (what the institute has purchased)
- Org Admin has full use of everything entitled to the tenant (no per-feature setup for Org Admin)
- Org Admin creates **tenant-local designations** and maps entitled features to each designation
- Org Admin creates Staff with a **required designation**; permissions follow that designation
- Prefer a **catalog + per-tenant module grant + designation templates + materialized staff grants** model

## 2. Non-goals

- Platform Admin fine-tuning individual sub-features inside a module
- Tenant self-serve billing / checkout
- Usage metering
- Multiple Org Admins per tenant
- Extra **system roles** named Manager / Registrar (those names may appear only as **tenant-defined designations**, not as `user_account.role` values)
- Per-staff permission overrides on top of a designation (deferred — see [07-FUTURE_BACKLOG.md](07-FUTURE_BACKLOG.md))

## 3. Access model (three layers)

```mermaid
flowchart TD
  catalog[Module and feature catalog]
  platform[PLATFORM_ADMIN] -->|tenant_module only| tenant[Tenant module entitlements]
  catalog --> platform
  tenant --> orgAdmin[ORG_ADMIN full entitled access]
  orgAdmin -->|designation_feature READ or WRITE| desig[Designations per tenant]
  orgAdmin -->|assigns designation| staff[STAFF users]
  desig -->|copy into staff_feature| staffFeat[staff_feature]
```

| Layer | Table(s) | Who sets | Effect |
|-------|----------|----------|--------|
| Catalog | `entitlement_module`, `entitlement_feature` | Product / seed | What exists in the product |
| Tenant entitlement | `tenant_module` | `PLATFORM_ADMIN` | Which packages this org may use |
| Designation template | `designation`, `designation_feature` | `ORG_ADMIN` | Permission templates for Staff in this org only |
| Staff permission (runtime) | `staff_feature` | Materialized from designation | What each Staff user may use |

**Rule:** When a module is enabled, **all active features** under that module are entitled for the tenant. Platform Admin does **not** toggle sub-features.

**Org Admin on module entitle / Org Admin create:**  
When Platform Admin enables modules for a tenant (or creates the tenant’s Org Admin), that Org Admin automatically has **full access** to every entitled feature. No `staff_feature` or designation rows are stored for Org Admin. Designations exist only to template **Staff** access.

**Designations are strictly tenant-scoped.** Org A never sees Org B’s designation names or permission maps. Example names (Registrar, Manager, Front Desk) are chosen by each Org Admin.

**Naming note:** A designation named “Teacher” is a normal tenant designation for STAFF accounts (faculty who also log in). There is no separate Teacher product module or faculty entity.

### Resolution for a Staff user on feature F

1. Parent module must be enabled for the tenant  
2. Staff must have a designation; `staff_feature` is the materialized copy of that designation’s grants  
3. A `staff_feature` row must exist for that user + F  
4. `access` is `READ` or `WRITE` (`WRITE` implies read)

### Resolution for Org Admin on feature F

1. Parent module enabled → Org Admin has **full access** to every entitled feature in that module (no `staff_feature` / designation needed)

**Platform Admin:** platform APIs only — cannot use tenant business features.

### Designation sync rules

1. Designation is the **source of truth** for Staff permissions in this version.  
2. Creating Staff or **changing** a staff member’s designation **re-copies** `designation_feature` → that user’s `staff_feature`.  
3. Editing a designation’s permissions **re-syncs** all Staff currently on that designation.  
4. Designation is **required** when creating Staff (when `MODULE_STAFF` is entitled).  
5. No per-staff overrides in this version.

---

## 4. Packaging overview

| Tier | Includes | Default |
|------|----------|---------|
| **Always on** | Profile & basics (`MODULE_INSTITUTE`); Academic (`MODULE_ACADEMIC`) | Locked on |
| **Core** | Student (`MODULE_STUDENT`); Activity logs (`MODULE_ACTIVITY`) | Enabled |
| **Add-on: Staff** | Staff users, designations, people profiles (including teaching staff) | Off |
| **Add-on: Salary** | Salary recording and reports for all staff with monthly salary | Off |
| **Add-on: Bulk upload** | Student / teacher bulk import | Off |
| **Add-on: Export** | Grid export to Excel / PDF | Off |
| **Add-on: Image upload** | Photos and institute logo | Off |

Future (catalog inactive): Attendance, Notifications, Examination.

**Org Admin:** always has full access to every module/feature Platform Admin has entitled for the tenant. Staff access comes from designations (including own vs org activity logs when those features are on the designation).

**Module dependencies (API):**

| Module | Requires |
|--------|----------|
| Student | Academic |

---

## 5. Catalog: modules and features

Stable codes — see `FeatureCodes.java`. Features exist for **Org Admin → designation → Staff** grants and runtime checks; they are not Platform Admin toggles.

### 5.1 Always on

#### `MODULE_INSTITUTE` — Profile & basics

| Feature code | Name | Notes |
|--------------|------|-------|
| `FEATURE_INSTITUTE_PROFILE` | Institute profile update | Org Admin only |
| `FEATURE_OWN_PROFILE` | Update profile | All users |
| `FEATURE_CHANGE_PASSWORD` | Change password | All users |
| `FEATURE_DASHBOARD` | Dashboard | Assignable to Staff via designation |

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
| `FEATURE_ACTIVITY_OWN` | Own activity logs | Staff: READ via designation |
| `FEATURE_ACTIVITY_ORG` | Organization activity logs | Staff: READ via designation; Org Admin always has both when module entitled |

### 5.3 Add-ons

#### `MODULE_STAFF`

| Feature code | Name | Notes |
|--------------|------|-------|
| `FEATURE_STAFF_USERS` | Staff | Org Admin only; people profiles including former “teachers” |
| `FEATURE_STAFF_PERMISSIONS` | Designations | Org Admin only |
| `FEATURE_STAFF_EXTRA_SEATS` | Extra seats | Optional seat packaging |

#### `MODULE_SALARY`

| Feature code | Name | Notes |
|--------------|------|-------|
| `FEATURE_SALARY_RECORD` | Salary recording (any payable staff) | |
| `FEATURE_SALARY_EDIT` | Salary payment edit / delete | |
| `FEATURE_SALARY_SHEET` | Salary report (all active staff) | Org Admin / designation WRITE/READ |
| `FEATURE_OWN_SALARY` | Own salary report | Staff only; auto when Salary entitled; not designation-gated |

#### `MODULE_BULK_UPLOAD`

| Feature code | Name |
|--------------|------|
| `FEATURE_STUDENT_BULK_UPLOAD` | Student bulk upload |

#### `MODULE_EXPORT`

| Feature code | Name |
|--------------|------|
| `FEATURE_EXPORT` | Export to Excel / PDF |

#### `MODULE_IMAGE_UPLOAD`

| Feature code | Name |
|--------------|------|
| `FEATURE_STUDENT_PHOTO` | Student picture |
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

### 6.3 `designation`

| Column | Notes |
|--------|-------|
| `tenant_id` | Owning institute; never shared across tenants |
| `name` | Unique per tenant (e.g. Registrar, Manager) |
| `description` | Optional |
| `status` | ACTIVE / INACTIVE |

### 6.4 `designation_feature`

| Column | Notes |
|--------|-------|
| `designation_id`, `feature_id` | Unique pair |
| `access` | `READ` or `WRITE` |
| — | Feature must be entitled and `assignable_to_staff` |

### 6.5 `staff_feature` (runtime grants)

| Column | Notes |
|--------|-------|
| `tenant_id`, `user_id`, `feature_id` | Scoped grant |
| `access` | `READ` or `WRITE` |

Materialized from the staff user’s designation. Authorization checks continue to read this table so enforcement stays simple.

### 6.6 `user_account.designation_id`

| Column | Notes |
|--------|-------|
| `designation_id` | FK; required for `STAFF` when Staff module is in use; null for Org Admin / Platform Admin |

---

## 7. Defaults on tenant create

1. Always-on modules (Profile & basics, Academic)  
2. Core modules with `default_enabled` (Student, Activity)  
3. Add-ons off until Platform Admin enables them  
4. One Org Admin with **full entitled access** immediately (no designation)  
5. No Staff and no designations until Org Admin creates them  

---

## 8. UX

### Platform Admin — institute → Module access

Sections: **Always on** · **Core** · **Add-ons**

- Module / package switches only  
- No sub-feature checkboxes  
- Creating / linking Org Admin does **not** require picking features — module entitle is enough  

### Org Admin — Designations

1. Requires Staff module entitled  
2. List / create / edit / deactivate designations (tenant-local names)  
3. Permission matrix: entitled features with `assignable_to_staff` → Off / READ / WRITE  
4. Saving permissions re-syncs all Staff on that designation (with clear confirmation)  

### Org Admin — Staff users

1. Create / edit Staff: pick a **designation** (required)  
2. Permissions apply from the designation (viewable; not free-form edited per user in this version)  
3. Changing designation re-copies grants for that user  
4. “Manage access” becomes change designation / view inherited grants (template edits live on Designations)  

### Frontend gating

- `/api/auth/me` → `entitledFeatures` + `featureAccess`  
- UI: `hasFeature` / `canWriteFeature`  

---

## 9. Enforcement

1. Feature entitled iff parent module is enabled (or always-on)  
2. `ORG_ADMIN` → allow if entitled  
3. `STAFF` → entitled **and** `staff_feature` grant (from designation)  
4. `PLATFORM_ADMIN` → platform APIs only  
5. Errors use feature **display names** via toast  
6. When Platform Admin disables a module, designation templates and staff grants for that module’s features must be pruned  

---

## 10. Decisions locked

1. Platform Admin configures **modules / main packages only**.  
2. Enabling a module entitles **all** of its active features; Org Admin gets full access automatically.  
3. Staff permissions are assigned via **tenant designations** (source of truth); `staff_feature` is the runtime copy.  
4. Changing designation or designation permissions re-applies grants; no per-staff overrides in this version.  
5. Designations are invisible across organizations.  
6. Bulk upload, Export, and Image upload are top-level packages.  
7. Attendance / Notification / Examination stay inactive until specified.  
8. System roles remain only three; designation names are not roles.  
