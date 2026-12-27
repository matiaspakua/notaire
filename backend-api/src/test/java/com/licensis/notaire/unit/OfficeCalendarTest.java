package com.licensis.notaire.unit;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.util.TimeZone;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.licensis.notaire.application.port.out.mfa.ClockPort;

/**
 * Issue #2617, scenario 9: the office day depends only on the instant, never on
 * the server zone. 02:59Z is still the previous day in Buenos Aires; 03:00Z is
 * the new day. The class is loaded by name so this test compiles before Green.
 */
@DisplayName("OfficeCalendar uses America/Argentina/Buenos_Aires (#2617)")
class OfficeCalendarTest {

    private static final String TYPE = "com.licensis.notaire.application.calendar.OfficeCalendar";
    private static final String[] ZONES = {
            "UTC", "America/Argentina/Buenos_Aires", "Europe/Madrid", "Pacific/Kiritimati"
    };

    @Test
    @DisplayName("officeDayAt0259ZIsThePreviousBuenosAiresDayInEveryServerZone")
    void officeDayAt0259ZIsThePreviousBuenosAiresDayInEveryServerZone() throws Exception {
        assertOfficeDay("2026-06-17T02:59:00Z", LocalDate.of(2026, 6, 16));
    }

    @Test
    @DisplayName("officeDayAt0300ZIsThatBuenosAiresDayInEveryServerZone")
    void officeDayAt0300ZIsThatBuenosAiresDayInEveryServerZone() throws Exception {
        assertOfficeDay("2026-06-17T03:00:00Z", LocalDate.of(2026, 6, 17));
    }

    private static void assertOfficeDay(String instant, LocalDate expected) throws Exception {
        TimeZone previous = TimeZone.getDefault();
        try {
            for (String zone : ZONES) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                assertThat(todayAt(Instant.parse(instant)))
                        .as("office day at %s with server zone %s", instant, zone)
                        .isEqualTo(expected);
            }
        } finally {
            TimeZone.setDefault(previous);
        }
    }

    private static LocalDate todayAt(Instant instant) throws Exception {
        Class<?> type;
        try {
            type = Class.forName(TYPE);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("OfficeCalendar is missing: " + TYPE, e);
        }
        ClockPort clock = () -> instant;
        Constructor<?> constructor = type.getConstructor(ClockPort.class);
        Object calendar = constructor.newInstance(clock);
        Method today = type.getMethod("today");
        return (LocalDate) today.invoke(calendar);
    }
}
