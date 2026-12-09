package com.tuitiondesk.util;

public final class TextNormalizer {

    private TextNormalizer() {
    }

    /** Trim whitespace; return null for blank values. Does not change casing. */
    public static String upper(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }

    public static String upperRequired(String value, String fieldLabel) {
        String normalized = upper(value);
        if (normalized == null) {
            throw new RuntimeException(fieldLabel + " is required");
        }
        return normalized;
    }
}
