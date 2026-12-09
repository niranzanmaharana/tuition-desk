package com.tuitiondesk.entitlement;

/** Stable entitlement codes — see docs/09-TENANT_ENTITLEMENTS.md. */
public final class FeatureCodes {

    private FeatureCodes() {}

    public static final String KIND_CORE = "CORE";
    public static final String KIND_ADVANCED = "ADVANCED";

    /** Always-on profile / institute basics (locked). */
    public static final String MODULE_INSTITUTE = "MODULE_INSTITUTE";
    public static final String MODULE_ACADEMIC = "MODULE_ACADEMIC";
    public static final String MODULE_STUDENT = "MODULE_STUDENT";
    /** @deprecated Retired — faculty are STAFF with designations. */
    public static final String MODULE_TEACHER = "MODULE_TEACHER";
    public static final String MODULE_STAFF = "MODULE_STAFF";
    /** Common salary package for all STAFF with monthly salary. */
    public static final String MODULE_SALARY = "MODULE_SALARY";
    public static final String MODULE_BULK_UPLOAD = "MODULE_BULK_UPLOAD";
    public static final String MODULE_EXPORT = "MODULE_EXPORT";
    public static final String MODULE_IMAGE_UPLOAD = "MODULE_IMAGE_UPLOAD";

    /** Legacy / future — kept in catalog inactive. */
    public static final String MODULE_ACTIVITY = "MODULE_ACTIVITY";
    public static final String MODULE_ATTENDANCE = "MODULE_ATTENDANCE";
    public static final String MODULE_NOTIFICATIONS = "MODULE_NOTIFICATIONS";
    public static final String MODULE_EXAMINATION = "MODULE_EXAMINATION";
    /** @deprecated Prefer {@link #MODULE_IMAGE_UPLOAD}. */
    public static final String MODULE_PROFILE_PICTURES = "MODULE_PROFILE_PICTURES";

    public static final String FEATURE_INSTITUTE_PROFILE = "FEATURE_INSTITUTE_PROFILE";
    public static final String FEATURE_INSTITUTE_LOGO = "FEATURE_INSTITUTE_LOGO";
    public static final String FEATURE_DASHBOARD = "FEATURE_DASHBOARD";
    public static final String FEATURE_OWN_PROFILE = "FEATURE_OWN_PROFILE";
    public static final String FEATURE_CHANGE_PASSWORD = "FEATURE_CHANGE_PASSWORD";
    public static final String FEATURE_OWN_PHOTO = "FEATURE_OWN_PHOTO";

    public static final String FEATURE_SUBJECTS = "FEATURE_SUBJECTS";
    public static final String FEATURE_COURSES = "FEATURE_COURSES";
    public static final String FEATURE_BATCHES = "FEATURE_BATCHES";

    public static final String FEATURE_STUDENT_REGISTER = "FEATURE_STUDENT_REGISTER";
    public static final String FEATURE_STUDENT_EDIT = "FEATURE_STUDENT_EDIT";
    public static final String FEATURE_STUDENT_PHOTO = "FEATURE_STUDENT_PHOTO";
    public static final String FEATURE_STUDENT_BULK_UPLOAD = "FEATURE_STUDENT_BULK_UPLOAD";
    public static final String FEATURE_ENROLLMENT = "FEATURE_ENROLLMENT";
    public static final String FEATURE_ENROLLMENT_BULK = "FEATURE_ENROLLMENT_BULK";
    public static final String FEATURE_FEE_RECORD = "FEATURE_FEE_RECORD";
    public static final String FEATURE_FEE_RECEIPT = "FEATURE_FEE_RECEIPT";
    public static final String FEATURE_FEE_EDIT = "FEATURE_FEE_EDIT";
    public static final String FEATURE_FEE_SHEET = "FEATURE_FEE_SHEET";
    public static final String FEATURE_FEE_COLLECTION_REPORT = "FEATURE_FEE_COLLECTION_REPORT";

    public static final String FEATURE_STAFF_USERS = "FEATURE_STAFF_USERS";
    public static final String FEATURE_STAFF_PERMISSIONS = "FEATURE_STAFF_PERMISSIONS";
    public static final String FEATURE_STAFF_PHOTO = "FEATURE_STAFF_PHOTO";
    public static final String FEATURE_STAFF_EXTRA_SEATS = "FEATURE_STAFF_EXTRA_SEATS";

    public static final String FEATURE_TEACHER_CRUD = "FEATURE_TEACHER_CRUD";
    public static final String FEATURE_TEACHER_BATCH_ASSIGN = "FEATURE_TEACHER_BATCH_ASSIGN";
    public static final String FEATURE_TEACHER_PHOTO = "FEATURE_TEACHER_PHOTO";
    public static final String FEATURE_TEACHER_BULK_UPLOAD = "FEATURE_TEACHER_BULK_UPLOAD";
    public static final String FEATURE_SALARY_RECORD = "FEATURE_SALARY_RECORD";
    public static final String FEATURE_SALARY_EDIT = "FEATURE_SALARY_EDIT";
    public static final String FEATURE_SALARY_SHEET = "FEATURE_SALARY_SHEET";
    /** Staff views their own salary sheet when MODULE_SALARY is entitled. */
    public static final String FEATURE_OWN_SALARY = "FEATURE_OWN_SALARY";

    public static final String FEATURE_EXPORT = "FEATURE_EXPORT";

    public static final String FEATURE_ACTIVITY_OWN = "FEATURE_ACTIVITY_OWN";
    public static final String FEATURE_ACTIVITY_ORG = "FEATURE_ACTIVITY_ORG";

    public static final String FEATURE_NOTIFY_FEE_DUE = "FEATURE_NOTIFY_FEE_DUE";
    public static final String FEATURE_NOTIFY_PAYMENT = "FEATURE_NOTIFY_PAYMENT";
    public static final String FEATURE_NOTIFY_SALARY = "FEATURE_NOTIFY_SALARY";
    public static final String FEATURE_NOTIFY_CHANNEL_EMAIL = "FEATURE_NOTIFY_CHANNEL_EMAIL";
    public static final String FEATURE_NOTIFY_CHANNEL_SMS = "FEATURE_NOTIFY_CHANNEL_SMS";

    public static final String ACCESS_READ = "READ";
    public static final String ACCESS_WRITE = "WRITE";
}
