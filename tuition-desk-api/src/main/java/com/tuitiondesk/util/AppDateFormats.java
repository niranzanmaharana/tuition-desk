package com.tuitiondesk.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Single source of truth for date/time display formats used across the app.
 * Change the pattern constants here to update Excel templates, messages, and formatting.
 */
public final class AppDateFormats {

    public static final String DATE = "dd-MM-yyyy";
    public static final String TIME = "HH:mm";
    public static final String DATE_TIME = DATE + " " + TIME;
    public static final String API_DATE = "yyyy-MM-dd";
    public static final String API_MONTH = "yyyy-MM";

    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE);
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern(TIME);
    public static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(DATE_TIME);
    public static final DateTimeFormatter API_DATE_FORMATTER = DateTimeFormatter.ofPattern(API_DATE);
    public static final DateTimeFormatter API_MONTH_FORMATTER = DateTimeFormatter.ofPattern(API_MONTH);

    private static final List<DateTimeFormatter> DATE_PARSE_FORMATTERS = List.of(
            DATE_FORMATTER,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            API_DATE_FORMATTER,
            DateTimeFormatter.ofPattern("MM/dd/yyyy")
    );

    private AppDateFormats() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : DATE_FORMATTER.format(date);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME_FORMATTER.format(dateTime);
    }

    public static String format(LocalTime time) {
        return time == null ? "" : TIME_FORMATTER.format(time);
    }

    public static String dateExample() {
        return format(LocalDate.of(2012, 5, 14));
    }

    public static String dateInstruction() {
        return "Date format: " + DATE + " (example: " + dateExample() + "). Time uses " + TIME + " (24-hour).";
    }

    public static String invalidDateMessage() {
        return "must be a valid date (" + DATE + "), e.g. " + dateExample();
    }

    /**
     * Parses common date strings, preferring the app display format.
     * Returns null for blank input; throws DateTimeParseException if none match.
     */
    public static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        DateTimeParseException last = null;
        for (DateTimeFormatter formatter : DATE_PARSE_FORMATTERS) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException ex) {
                last = ex;
            }
        }
        if (last != null) {
            throw last;
        }
        throw new DateTimeParseException("Unparseable date: " + value, value, 0);
    }
}
