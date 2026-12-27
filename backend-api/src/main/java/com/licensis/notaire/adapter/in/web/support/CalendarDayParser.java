package com.licensis.notaire.adapter.in.web.support;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * One strict parser for a calendar day (#2617). Accepts only a real {@code yyyy-MM-dd}
 * day. Absent, {@code null} or blank means no date. A time, a zone, a local form or an
 * impossible day is refused.
 */
public final class CalendarDayParser {

    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private CalendarDayParser() {
    }

    public static LocalDate parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value, DAY);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("unreadable calendar day");
        }
    }
}
