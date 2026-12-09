package com.tuitiondesk.config;

import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.entity.EntitlementFeature;
import com.tuitiondesk.entity.EntitlementModule;
import com.tuitiondesk.repository.EntitlementFeatureRepository;
import com.tuitiondesk.repository.EntitlementModuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds Platform Admin packaging catalog — see docs/09-TENANT_ENTITLEMENTS.md.
 */
@Component
@Order(50)
public class EntitlementCatalogSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EntitlementCatalogSeeder.class);

    private final EntitlementModuleRepository moduleRepository;
    private final EntitlementFeatureRepository featureRepository;

    public EntitlementCatalogSeeder(
            EntitlementModuleRepository moduleRepository,
            EntitlementFeatureRepository featureRepository) {
        this.moduleRepository = moduleRepository;
        this.featureRepository = featureRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // --- Always on (locked) ---
        EntitlementModule institute = upsertModule(
                FeatureCodes.MODULE_INSTITUTE,
                "Profile & basics",
                "Institute profile, own profile, password, and dashboard. Always on.",
                FeatureCodes.KIND_CORE, 10, true, true, true, true);

        // --- Core ---
        EntitlementModule academic = upsertModule(
                FeatureCodes.MODULE_ACADEMIC,
                "Academic",
                "Subjects, courses, and batches. Always on.",
                FeatureCodes.KIND_CORE, 20, true, true, true, true);
        EntitlementModule student = upsertModule(
                FeatureCodes.MODULE_STUDENT,
                "Student",
                "Students, enrollments, fees, and payment reports. Org Admin assigns Staff access.",
                FeatureCodes.KIND_CORE, 30, true, false, true, true);
        EntitlementModule activity = upsertModule(
                FeatureCodes.MODULE_ACTIVITY,
                "Activity logs",
                "Own and organization activity history. Org Admin assigns who can view which scope.",
                FeatureCodes.KIND_CORE, 35, true, false, true, true);

        // --- Add-ons (disabled by default) ---
        EntitlementModule staff = upsertModule(
                FeatureCodes.MODULE_STAFF,
                "Staff",
                "Staff users, designations, and people profiles (including teaching staff).",
                FeatureCodes.KIND_ADVANCED, 40, true, false, false, true);
        EntitlementModule salary = upsertModule(
                FeatureCodes.MODULE_SALARY,
                "Salary",
                "Salary recording and reports for all staff with a monthly salary.",
                FeatureCodes.KIND_ADVANCED, 45, true, false, false, true);
        // Retired: faculty are STAFF + designation (e.g. TEACHER)
        EntitlementModule teacher = upsertModule(
                FeatureCodes.MODULE_TEACHER,
                "Teacher (legacy)",
                "Replaced by Staff + Salary. Faculty are staff accounts with a designation.",
                FeatureCodes.KIND_ADVANCED, 200, false, false, false, false);
        EntitlementModule bulkUpload = upsertModule(
                FeatureCodes.MODULE_BULK_UPLOAD,
                "Bulk upload",
                "Bulk import for students (and staff later).",
                FeatureCodes.KIND_ADVANCED, 60, true, false, false, true);
        EntitlementModule export = upsertModule(
                FeatureCodes.MODULE_EXPORT,
                "Export",
                "Export grids to Excel / PDF.",
                FeatureCodes.KIND_ADVANCED, 70, true, false, false, true);
        EntitlementModule imageUpload = upsertModule(
                FeatureCodes.MODULE_IMAGE_UPLOAD,
                "Image upload",
                "Photos and institute logo uploads.",
                FeatureCodes.KIND_ADVANCED, 80, true, false, false, true);

        // Future / legacy modules — keep rows but hide from Platform Admin
        upsertModule(FeatureCodes.MODULE_ATTENDANCE, "Attendance", "Future.", FeatureCodes.KIND_ADVANCED, 210, false, false, false, false);
        upsertModule(FeatureCodes.MODULE_NOTIFICATIONS, "Notification", "Future.", FeatureCodes.KIND_ADVANCED, 220, false, false, false, false);
        upsertModule(FeatureCodes.MODULE_EXAMINATION, "Examination", "Future.", FeatureCodes.KIND_ADVANCED, 230, false, false, false, false);
        upsertModule(FeatureCodes.MODULE_PROFILE_PICTURES, "Profile pictures (legacy)", "Replaced by Image upload.", FeatureCodes.KIND_ADVANCED, 240, false, false, false, false);

        // Features are never toggled by Platform Admin (platformConfigurable=false).
        // Module on → all active features entitled; Org Admin assigns Staff READ/WRITE.
        upsertFeature(institute, FeatureCodes.FEATURE_INSTITUTE_PROFILE, "Institute profile update",
                "Org Admin only. Always on.", true, false, true, true, null, 10, true, true, false);
        upsertFeature(institute, FeatureCodes.FEATURE_OWN_PROFILE, "Update profile",
                "All users. Always on.", true, false, true, true, null, 20, true, true, false);
        upsertFeature(institute, FeatureCodes.FEATURE_CHANGE_PASSWORD, "Change password",
                "All users. Always on.", true, false, true, true, null, 30, true, true, false);
        upsertFeature(institute, FeatureCodes.FEATURE_DASHBOARD, "Dashboard",
                null, true, true, true, false, null, 40, true, false, false);

        upsertFeature(academic, FeatureCodes.FEATURE_SUBJECTS, "Subjects", null, true, true, true, true, null, 10, true, false, false);
        upsertFeature(academic, FeatureCodes.FEATURE_COURSES, "Courses", null, true, true, true, true, null, 20, true, false, false);
        upsertFeature(academic, FeatureCodes.FEATURE_BATCHES, "Batches", null, true, true, true, true, null, 30, true, false, false);

        upsertFeature(student, FeatureCodes.FEATURE_STUDENT_REGISTER, "Student registration", null, true, true, true, true, null, 10, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_STUDENT_EDIT, "Student edit / delete", null, true, true, true, true, null, 20, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_ENROLLMENT, "Student enrollment", null, true, true, true, true, null, 30, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_ENROLLMENT_BULK, "Student bulk enrollment", null, true, true, true, true, null, 40, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_FEE_RECORD, "Payment recording", null, true, true, true, true, null, 50, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_FEE_RECEIPT, "Payment receipt download", null, true, true, true, false, null, 60, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_FEE_EDIT, "Payment edit / delete", null, true, true, true, true, null, 70, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_FEE_SHEET, "Payment report (sheet)", null, true, true, true, false, null, 80, true, false, false);
        upsertFeature(student, FeatureCodes.FEATURE_FEE_COLLECTION_REPORT, "Payment report (collection)", null, true, true, true, false, null, 90, true, false, false);

        upsertFeature(activity, FeatureCodes.FEATURE_ACTIVITY_OWN, "Own activity logs",
                "View the signed-in user's activity.", true, true, true, false, null, 10, true, false, false);
        upsertFeature(activity, FeatureCodes.FEATURE_ACTIVITY_ORG, "Organization activity logs",
                "View activity across the institute.", true, true, true, false, null, 20, true, false, false);

        upsertFeature(salary, FeatureCodes.FEATURE_SALARY_RECORD, "Salary recording", null, true, true, true, true, null, 10, true, false, false);
        upsertFeature(salary, FeatureCodes.FEATURE_SALARY_EDIT, "Salary payment edit / delete", null, true, true, true, true, null, 20, true, false, false);
        upsertFeature(salary, FeatureCodes.FEATURE_SALARY_SHEET, "Salary report", null, true, true, true, false, null, 30, true, false, false);
        upsertFeature(salary, FeatureCodes.FEATURE_OWN_SALARY, "Own salary report",
                "Staff can view their own salary sheet when Salary is entitled. Not designation-gated.",
                true, false, true, false, null, 40, true, false, false);

        upsertFeature(teacher, FeatureCodes.FEATURE_TEACHER_CRUD, "Teacher (legacy)",
                "Replaced by Staff users.", true, true, true, true, null, 10, false, false, false);
        upsertFeature(teacher, FeatureCodes.FEATURE_TEACHER_BATCH_ASSIGN, "Teacher batch assignment (legacy)",
                null, true, true, true, true, FeatureCodes.FEATURE_BATCHES, 20, false, false, false);

        upsertFeature(staff, FeatureCodes.FEATURE_STAFF_USERS, "Staff", null, true, false, true, true, null, 10, true, false, false);
        upsertFeature(staff, FeatureCodes.FEATURE_STAFF_PERMISSIONS, "Designations",
                "Org Admin only. Create designations and map feature access for Staff.",
                true, false, true, true, null, 20, true, false, false);
        upsertFeature(staff, FeatureCodes.FEATURE_STAFF_EXTRA_SEATS, "Extra seats", null, true, false, true, false, null, 30, true, false, false);

        upsertFeature(bulkUpload, FeatureCodes.FEATURE_STUDENT_BULK_UPLOAD, "Student bulk upload", null, true, true, true, true, null, 10, true, false, false);
        upsertFeature(bulkUpload, FeatureCodes.FEATURE_TEACHER_BULK_UPLOAD, "Teacher bulk upload (legacy)",
                "Replaced by staff profiles.", true, true, true, true, null, 20, false, false, false);

        upsertFeature(export, FeatureCodes.FEATURE_EXPORT, "Export to Excel / PDF", null, true, true, true, false, null, 10, true, false, false);

        upsertFeature(imageUpload, FeatureCodes.FEATURE_STUDENT_PHOTO, "Student picture", null, true, true, true, true, null, 10, true, false, false);
        upsertFeature(imageUpload, FeatureCodes.FEATURE_TEACHER_PHOTO, "Teacher picture (legacy)",
                "Use Staff picture.", true, true, true, true, null, 20, false, false, false);
        upsertFeature(imageUpload, FeatureCodes.FEATURE_INSTITUTE_LOGO, "Institute logo", null, true, false, true, true, null, 30, true, false, false);
        upsertFeature(imageUpload, FeatureCodes.FEATURE_OWN_PHOTO, "Profile picture", null, true, true, true, true, null, 40, true, false, false);
        upsertFeature(imageUpload, FeatureCodes.FEATURE_STAFF_PHOTO, "Staff picture", null, true, true, true, true, null, 50, true, false, false);

        log.info("Entitlement catalog seeded/updated (refined packaging)");
    }

    private EntitlementModule upsertModule(
            String code,
            String name,
            String description,
            String kind,
            int sortOrder,
            boolean active,
            boolean alwaysOn,
            boolean defaultEnabled,
            boolean platformConfigurable) {
        EntitlementModule module = moduleRepository.findByCode(code).orElseGet(EntitlementModule::new);
        module.setCode(code);
        module.setName(name);
        module.setDescription(description);
        module.setKind("ADDON".equalsIgnoreCase(kind) ? FeatureCodes.KIND_ADVANCED : kind);
        module.setSortOrder(sortOrder);
        module.setActive(active);
        module.setAlwaysOn(alwaysOn);
        module.setDefaultEnabled(defaultEnabled);
        module.setPlatformConfigurable(platformConfigurable);
        return moduleRepository.save(module);
    }

    private void upsertFeature(
            EntitlementModule module,
            String code,
            String name,
            String description,
            boolean defaultEnabled,
            boolean assignableToStaff,
            boolean supportsRead,
            boolean supportsWrite,
            String dependsOn,
            int sortOrder,
            boolean active,
            boolean alwaysOn,
            boolean platformConfigurable) {
        EntitlementFeature feature = featureRepository.findByCode(code).orElseGet(EntitlementFeature::new);
        feature.setModule(module);
        feature.setCode(code);
        feature.setName(name);
        feature.setDescription(description);
        feature.setDefaultEnabled(defaultEnabled);
        feature.setAssignableToStaff(assignableToStaff);
        feature.setSupportsRead(supportsRead);
        feature.setSupportsWrite(supportsWrite);
        feature.setDependsOnFeatureCode(dependsOn);
        feature.setSortOrder(sortOrder);
        feature.setActive(active);
        feature.setAlwaysOn(alwaysOn);
        feature.setPlatformConfigurable(platformConfigurable);
        featureRepository.save(feature);
    }
}
