package com.tuitiondesk.entity;

/**
 * Application roles — see docs/05-AUTH_RBAC.md.
 * Tenant feature access for STAFF is granted via entitlements, not extra roles.
 */
public enum Role {
    PLATFORM_ADMIN,
    ORG_ADMIN,
    STAFF
}
