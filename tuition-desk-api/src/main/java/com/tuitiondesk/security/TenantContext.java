package com.tuitiondesk.security;

import com.tuitiondesk.entity.Role;

public final class TenantContext {

    private static final ThreadLocal<AuthPrincipal> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(AuthPrincipal principal) {
        CURRENT.set(principal);
    }

    public static AuthPrincipal get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static Long requireTenantId() {
        AuthPrincipal principal = CURRENT.get();
        if (principal == null || principal.tenantId() == null) {
            throw new IllegalStateException("Tenant context required for this operation");
        }
        return principal.tenantId();
    }

    public static boolean isPlatformAdmin() {
        AuthPrincipal principal = CURRENT.get();
        return principal != null && principal.role() == Role.PLATFORM_ADMIN;
    }

    public record AuthPrincipal(
            Long userId,
            String username,
            Role role,
            Long tenantId,
            String tenantCode,
            String tenantName
    ) {
    }
}
