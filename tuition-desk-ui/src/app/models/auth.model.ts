export type UserRole =
  | 'PLATFORM_ADMIN'
  | 'ORG_ADMIN'
  | 'STAFF';

/** Roles an Org Admin may assign when creating staff. */
export const TENANT_ASSIGNABLE_ROLES: UserRole[] = ['STAFF'];

export const ROLE_LABELS: Record<UserRole, string> = {
  PLATFORM_ADMIN: 'Platform Admin',
  ORG_ADMIN: 'Org Admin',
  STAFF: 'Staff'
};

export type FeatureAccess = 'READ' | 'WRITE';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface AuthSession {
  token: string;
  userId: number;
  username: string;
  fullName?: string;
  role: UserRole;
  tenantId?: number | null;
  tenantCode?: string | null;
  tenantName?: string | null;
  hasLogo?: boolean;
  /** Public path to logo file, e.g. `/uploads/logos/tenant-1.png`. */
  logoUrl?: string | null;
  hasPhoto?: boolean;
  /** Public path to profile photo, e.g. `/uploads/users/user-12.jpg`. */
  photoUrl?: string | null;
  /** Feature codes the user may use (Phase 4). */
  entitledFeatures?: string[];
  /** Per-feature access for the current user (Phase 4). */
  featureAccess?: Record<string, FeatureAccess>;
}

export interface Tenant {
  id?: number;
  name: string;
  /** Auto-generated on create; optional in create payload. */
  code?: string;
  status?: string;
  address?: string | null;
  city?: string | null;
  email?: string | null;
  contactNumber?: string | null;
  website?: string | null;
  hasLogo?: boolean;
  logoUrl?: string | null;
  adminCount?: number;
  createdDate?: string;
}

export interface CreateTenantAdminRequest {
  username: string;
  password: string;
  fullName?: string;
}

export interface UserAccount {
  id?: number;
  username: string;
  password?: string;
  fullName?: string;
  role: UserRole | string;
  status?: string;
  tenantId?: number;
  createdDate?: string;
  permissions?: StaffFeatureGrant[];
}

export interface StaffFeatureGrant {
  featureCode: string;
  access: FeatureAccess;
}
