package com.tuitiondesk.util;

import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Alphanumeric business codes that end with a sequence number,
 * e.g. {@code G10MATH01}, {@code EVE12}.
 */
public final class EntityCode {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9-]*\\d+$");
    private static final Pattern TRAILING_DIGITS = Pattern.compile("(\\d+)$");
    private static final int DEFAULT_PREFIX_LEN = 8;
    private static final int SEQUENCE_WIDTH = 2;

    private EntityCode() {
    }

    public static String normalizeRequired(String value, String fieldLabel) {
        String normalized = normalize(value);
        if (normalized == null) {
            throw new RuntimeException(fieldLabel + " is required");
        }
        if (!CODE_PATTERN.matcher(normalized).matches()) {
            throw new RuntimeException(fieldLabel
                    + " must be alphanumeric (letters, digits, optional hyphens) and end with a number");
        }
        return normalized;
    }

    public static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().toUpperCase(Locale.ROOT);
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * Builds a letter/digit prefix from a display name (trailing digits stripped
     * so a sequence can be appended). Falls back to {@code fallback} when empty.
     */
    public static String prefixFromName(String name, String fallback) {
        String source = name != null ? name : "";
        String cleaned = source.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        cleaned = cleaned.replaceAll("\\d+$", "");
        if (cleaned.isEmpty()) {
            cleaned = fallback != null ? fallback.toUpperCase(Locale.ROOT) : "X";
        }
        if (cleaned.length() > DEFAULT_PREFIX_LEN) {
            cleaned = cleaned.substring(0, DEFAULT_PREFIX_LEN);
        }
        return cleaned;
    }

    /**
     * Next code for {@code prefix} given existing codes: {@code PREFIX01}, {@code PREFIX02}, …
     */
    public static String nextCode(String prefix, Collection<String> existingCodes) {
        String safePrefix = prefix == null || prefix.isBlank() ? "X" : prefix.toUpperCase(Locale.ROOT);
        int max = 0;
        if (existingCodes != null) {
            for (String code : existingCodes) {
                if (code == null) {
                    continue;
                }
                String normalized = code.trim().toUpperCase(Locale.ROOT);
                if (!normalized.startsWith(safePrefix)) {
                    continue;
                }
                String suffix = normalized.substring(safePrefix.length());
                if (!suffix.matches("\\d+")) {
                    continue;
                }
                try {
                    max = Math.max(max, Integer.parseInt(suffix));
                } catch (NumberFormatException ignored) {
                    // skip malformed
                }
            }
        }
        int next = max + 1;
        return safePrefix + String.format(Locale.ROOT, "%0" + SEQUENCE_WIDTH + "d", next);
    }

    public static boolean looksLikeCode(String value) {
        String normalized = normalize(value);
        return normalized != null && CODE_PATTERN.matcher(normalized).matches();
    }

    public static Integer trailingSequence(String code) {
        if (code == null) {
            return null;
        }
        Matcher matcher = TRAILING_DIGITS.matcher(code.trim().toUpperCase(Locale.ROOT));
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
