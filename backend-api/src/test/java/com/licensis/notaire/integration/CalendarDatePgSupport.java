package com.licensis.notaire.integration;

import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariDataSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Zone switching and SQL day reads for the calendar-date tests of issue #2617.
 * The stored day is always read as text, never through a Java date.
 */
final class CalendarDatePgSupport {

    static final String[] ZONES = {
            "America/Argentina/Buenos_Aires",
            "UTC",
            "Europe/Madrid",
            "Pacific/Kiritimati"
    };

    static final String[] DAYS = {"2026-06-16", "2024-02-29", "2008-10-19"};

    private static final AtomicInteger SEQ = new AtomicInteger((int) (System.nanoTime() % 100_000));

    private CalendarDatePgSupport() {}

    static int nextId() {
        return 700_000 + SEQ.incrementAndGet();
    }

    static MockMvc mockMvc(WebApplicationContext context) {
        return MockMvcBuilders.webAppContextSetup(context).build();
    }

    static TimeZone enterZone(String zone, DataSource dataSource) {
        TimeZone previous = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        dropPooledConnections(dataSource);
        return previous;
    }

    static void leaveZone(TimeZone previous, DataSource dataSource) {
        TimeZone.setDefault(previous);
        dropPooledConnections(dataSource);
    }

    static void dropPooledConnections(DataSource dataSource) {
        if (dataSource instanceof HikariDataSource hikari && hikari.getHikariPoolMXBean() != null) {
            hikari.getHikariPoolMXBean().softEvictConnections();
        }
    }

    static String sqlDay(JdbcTemplate jdbc, String table, String column, String idColumn, int id) {
        return jdbc.queryForObject(
                "SELECT CAST(" + column + " AS VARCHAR) FROM " + table + " WHERE " + idColumn + " = ?",
                String.class,
                id);
    }

    static JsonNode postCreated(MockMvc mockMvc, ObjectMapper mapper, String url, String body) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    static String calendarDay(String value) {
        if (value == null || value.length() < 10) {
            return value;
        }
        return value.substring(0, 10);
    }
}
