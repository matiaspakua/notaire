package com.licensis.notaire.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Method;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Issue #2617, scenario 4: one strict parser accepts only a real yyyy-MM-dd day.
 * The class is loaded by name so this test compiles before Green adds it.
 */
@DisplayName("CalendarDayParser accepts only a real yyyy-MM-dd day (#2617)")
class CalendarDayParserTest {

    private static final String PARSER = "com.licensis.notaire.adapter.in.web.support.CalendarDayParser";

    @Test
    @DisplayName("parsesARealDay")
    void parsesARealDay() throws Exception {
        assertThat(parse("2026-06-16")).isEqualTo(LocalDate.of(2026, 6, 16));
        assertThat(parse("2024-02-29")).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(parse("2008-10-19")).isEqualTo(LocalDate.of(2008, 10, 19));
    }

    @Test
    @DisplayName("absentNullAndEmptyMeanNoDate")
    void absentNullAndEmptyMeanNoDate() throws Exception {
        assertThat(parse(null)).isNull();
        assertThat(parse("")).isNull();
        assertThat(parse("   ")).isNull();
    }

    @Test
    @DisplayName("rejectsATimeAZoneAnImpossibleDayAndANonText")
    void rejectsATimeAZoneAnImpossibleDayAndANonText() {
        for (String bad : new String[] {
                "2026-06-16T00:00:00Z",
                "2026-06-16T22:00-03:00",
                "2026-02-30",
                "16/06/2026",
                "2026-6-16"
        }) {
            assertThatThrownBy(() -> parse(bad))
                    .as(bad)
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageNotContaining("CalendarDayParser is missing");
        }
    }

    private static LocalDate parse(String value) throws Exception {
        Class<?> type;
        try {
            type = Class.forName(PARSER);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("CalendarDayParser is missing: " + PARSER, e);
        }
        Method method = type.getMethod("parse", String.class);
        try {
            return (LocalDate) method.invoke(null, value);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }
}
