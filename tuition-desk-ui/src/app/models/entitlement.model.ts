export interface EntitlementFeature {
  id?: number;
  code: string;
  name: string;
  description?: string | null;
  defaultEnabled?: boolean;
  assignableToStaff?: boolean;
  supportsRead?: boolean;
  supportsWrite?: boolean;
  dependsOnFeatureCode?: string | null;
  sortOrder?: number;
  active?: boolean;
  alwaysOn?: boolean;
  platformConfigurable?: boolean;
  enabled?: boolean | null;
}

export interface EntitlementModule {
  id?: number;
  code: string;
  name: string;
  description?: string | null;
  kind?: string;
  sortOrder?: number;
  active?: boolean;
  alwaysOn?: boolean;
  defaultEnabled?: boolean;
  platformConfigurable?: boolean;
  enabled?: boolean | null;
  seatLimit?: number | null;
  features?: EntitlementFeature[];
}

export interface TenantEntitlements {
  tenantId: number;
  modules: EntitlementModule[];
}

/** Stable feature codes used for UI gating (mirror API FeatureCodes). */
export const FeatureCodes = {
  FEATURE_INSTITUTE_PROFILE: 'FEATURE_INSTITUTE_PROFILE',
  FEATURE_INSTITUTE_LOGO: 'FEATURE_INSTITUTE_LOGO',
  FEATURE_DASHBOARD: 'FEATURE_DASHBOARD',
  FEATURE_OWN_PROFILE: 'FEATURE_OWN_PROFILE',
  FEATURE_CHANGE_PASSWORD: 'FEATURE_CHANGE_PASSWORD',
  FEATURE_OWN_PHOTO: 'FEATURE_OWN_PHOTO',
  FEATURE_SUBJECTS: 'FEATURE_SUBJECTS',
  FEATURE_COURSES: 'FEATURE_COURSES',
  FEATURE_BATCHES: 'FEATURE_BATCHES',
  FEATURE_STUDENT_REGISTER: 'FEATURE_STUDENT_REGISTER',
  FEATURE_STUDENT_EDIT: 'FEATURE_STUDENT_EDIT',
  FEATURE_STUDENT_PHOTO: 'FEATURE_STUDENT_PHOTO',
  FEATURE_STUDENT_BULK_UPLOAD: 'FEATURE_STUDENT_BULK_UPLOAD',
  FEATURE_ENROLLMENT: 'FEATURE_ENROLLMENT',
  FEATURE_ENROLLMENT_BULK: 'FEATURE_ENROLLMENT_BULK',
  FEATURE_FEE_RECORD: 'FEATURE_FEE_RECORD',
  FEATURE_FEE_RECEIPT: 'FEATURE_FEE_RECEIPT',
  FEATURE_FEE_EDIT: 'FEATURE_FEE_EDIT',
  FEATURE_FEE_SHEET: 'FEATURE_FEE_SHEET',
  FEATURE_FEE_COLLECTION_REPORT: 'FEATURE_FEE_COLLECTION_REPORT',
  FEATURE_STAFF_USERS: 'FEATURE_STAFF_USERS',
  FEATURE_STAFF_PERMISSIONS: 'FEATURE_STAFF_PERMISSIONS',
  FEATURE_STAFF_PHOTO: 'FEATURE_STAFF_PHOTO',
  FEATURE_STAFF_EXTRA_SEATS: 'FEATURE_STAFF_EXTRA_SEATS',
  FEATURE_TEACHER_CRUD: 'FEATURE_TEACHER_CRUD',
  FEATURE_TEACHER_BATCH_ASSIGN: 'FEATURE_TEACHER_BATCH_ASSIGN',
  FEATURE_TEACHER_PHOTO: 'FEATURE_TEACHER_PHOTO',
  FEATURE_TEACHER_BULK_UPLOAD: 'FEATURE_TEACHER_BULK_UPLOAD',
  FEATURE_SALARY_RECORD: 'FEATURE_SALARY_RECORD',
  FEATURE_SALARY_EDIT: 'FEATURE_SALARY_EDIT',
  FEATURE_SALARY_SHEET: 'FEATURE_SALARY_SHEET',
  FEATURE_EXPORT: 'FEATURE_EXPORT',
  FEATURE_ACTIVITY_OWN: 'FEATURE_ACTIVITY_OWN',
  FEATURE_ACTIVITY_ORG: 'FEATURE_ACTIVITY_ORG'
} as const;
