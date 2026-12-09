package com.tuitiondesk.util;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Institute identity codes (uppercase, no spaces/special chars).
 *
 * <pre>
 * Tenant:  {PREFIX}{YY}{SEQ4}     e.g. DCOA260001, PROD260002
 * Student: {PREFIX}{YY}S{SEQ4}    e.g. DCOA26S0001
 * Staff:   {PREFIX}{YY}E{SEQ4}    e.g. PROD26E0001
 * </pre>
 *
 * PREFIX rules from institute name:
 * <ul>
 *   <li>Single word → first 4 letters (Prodigy → PROD)</li>
 *   <li>Multiple words → 1st of word1 + first 2 of word2 + 1st of word3
 *       (or 3rd letter of word2 if no third word): Devine Coaching Center → DCOA</li>
 * </ul>
 */
public final class InstituteCodeGenerator {

    private static final Pattern TENANT_CODE = Pattern.compile("^([A-Z]+)(\\d{2})(\\d{4})$");
    private static final Pattern MEMBER_CODE = Pattern.compile("^([A-Z]+)(\\d{2})([SE])(\\d{4})$");

    private InstituteCodeGenerator() {
    }

    public static String currentYearSuffix() {
        int year = LocalDate.now().getYear() % 100;
        return String.format(Locale.ROOT, "%02d", year);
    }

    /**
     * Letter prefix derived from an institute / person-facing name (4 letters when possible).
     */
    public static String deriveNamePrefix(String name) {
        List<String> words = words(name);
        if (words.isEmpty()) {
            return "INST";
        }
        String prefix;
        if (words.size() == 1) {
            prefix = take(words.get(0), 4);
        } else {
            String w1 = words.get(0);
            String w2 = words.get(1);
            StringBuilder sb = new StringBuilder();
            sb.append(take(w1, 1));
            sb.append(take(w2, 2));
            if (words.size() >= 3) {
                sb.append(take(words.get(2), 1));
            } else if (w2.length() >= 3) {
                sb.append(w2.charAt(2));
            } else {
                sb.append('X');
            }
            prefix = sb.toString();
        }
        prefix = prefix.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        if (prefix.length() < 3) {
            prefix = (prefix + "XXXX").substring(0, 4);
        }
        if (prefix.length() > 4) {
            prefix = prefix.substring(0, 4);
        }
        return prefix;
    }

    /** Full tenant code: PREFIX + YY + SEQ4 */
    public static String tenantCode(String namePrefix, String yy, int sequence) {
        return sanitize(namePrefix) + yy + formatSeq(sequence);
    }

    /** Student registration number: PREFIX + YY + S + SEQ4 */
    public static String studentCode(String tenantPrefix, String yy, int sequence) {
        return sanitize(tenantPrefix) + yy + "S" + formatSeq(sequence);
    }

    /** Staff code: PREFIX + YY + E + SEQ4 */
    public static String staffCode(String tenantPrefix, String yy, int sequence) {
        return sanitize(tenantPrefix) + yy + "E" + formatSeq(sequence);
    }

    /**
     * Letter prefix from an existing tenant code (DCOA260001 → DCOA).
     * Falls back to deriveNamePrefix(tenantName) when the code is legacy/non-matching.
     */
    public static String tenantLetterPrefix(String tenantCode, String tenantName) {
        if (tenantCode != null) {
            Matcher m = TENANT_CODE.matcher(tenantCode.trim().toUpperCase(Locale.ROOT));
            if (m.matches()) {
                return m.group(1);
            }
            String letters = tenantCode.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
            if (letters.length() >= 3) {
                return letters.length() > 4 ? letters.substring(0, 4) : letters;
            }
        }
        return deriveNamePrefix(tenantName);
    }

    public static Integer parseTrailingSequence(String code) {
        if (code == null || code.length() < 4) {
            return null;
        }
        String upper = code.trim().toUpperCase(Locale.ROOT);
        Matcher tenant = TENANT_CODE.matcher(upper);
        if (tenant.matches()) {
            return Integer.parseInt(tenant.group(3));
        }
        Matcher member = MEMBER_CODE.matcher(upper);
        if (member.matches()) {
            return Integer.parseInt(member.group(4));
        }
        String tail = upper.substring(upper.length() - 4);
        if (tail.chars().allMatch(Character::isDigit)) {
            return Integer.parseInt(tail);
        }
        return null;
    }

    public static boolean isStudentCodeForYear(String code, String tenantPrefix, String yy) {
        if (code == null) {
            return false;
        }
        String expectedStart = sanitize(tenantPrefix) + yy + "S";
        return code.toUpperCase(Locale.ROOT).startsWith(expectedStart);
    }

    public static boolean isStaffCodeForYear(String code, String tenantPrefix, String yy) {
        if (code == null) {
            return false;
        }
        String expectedStart = sanitize(tenantPrefix) + yy + "E";
        return code.toUpperCase(Locale.ROOT).startsWith(expectedStart);
    }

    public static String formatSeq(int sequence) {
        if (sequence < 1 || sequence > 9999) {
            throw new IllegalArgumentException("Sequence must be 1..9999");
        }
        return String.format(Locale.ROOT, "%04d", sequence);
    }

    private static String sanitize(String prefix) {
        String cleaned = prefix == null ? "" : prefix.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        if (cleaned.isEmpty()) {
            return "INST";
        }
        return cleaned;
    }

    private static List<String> words(String name) {
        List<String> out = new ArrayList<>();
        if (name == null || name.isBlank()) {
            return out;
        }
        for (String raw : name.trim().split("\\s+")) {
            String letters = raw.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
            if (!letters.isEmpty()) {
                out.add(letters);
            }
        }
        return out;
    }

    private static String take(String word, int n) {
        if (word == null || word.isEmpty() || n <= 0) {
            return "";
        }
        return word.length() <= n ? word : word.substring(0, n);
    }
}
