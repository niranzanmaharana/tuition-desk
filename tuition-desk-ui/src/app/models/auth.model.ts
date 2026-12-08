export type UserRole =
  | 'PLATFORM_ADMIN'
  | 'ORG_ADMIN'
  | 'MANAGER'
  | 'REGISTRAR';

/** Tenant staff roles an Org Admin may assign. */
export const TENANT_ASSIGNABLE_ROLES: UserRole[] = ['ORG_ADMIN', 'MANAGER', 'REGISTRAR'];

export const ROLE_LABELS: Record<UserRole, string> = {
  PLATFORM_ADMIN: 'Platform Admin',
  ORG_ADMIN: 'Org Admin',
  MANAGER: 'Manager',
  REGISTRAR: 'Registrar'
};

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
}
