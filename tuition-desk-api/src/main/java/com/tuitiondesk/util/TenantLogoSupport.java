package com.tuitiondesk.util;

import java.util.Locale;
import java.util.Set;

public final class TenantLogoSupport {

    public static final long MAX_LOGO_BYTES = 2L * 1024 * 1024;
    public static final Set<String> ALLOWED_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/jpg",
            "image/webp",
            "image/gif"
    );

    private TenantLogoSupport() {
    }

    public static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "";
        }
        return contentType.trim().toLowerCase(Locale.ROOT);
    }
}
