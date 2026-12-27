package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.TimeZone;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.application.port.out.mfa.ClockPort;

/**
 * Issue #2617, scenario 9: at 22:00 in Buenos Aires (2026-06-17T01:00Z) a
 * management opened on a UTC server gets the Buenos Aires day 2026-06-16.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import(ManagementStartDateOfficeDayIntegrationTest.FixedClock.class)
@Tag("pg-integration")
@DisplayName("Management start date is the office day (#2617)")
class ManagementStartDateOfficeDayIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private DataSource dataSource;

    private final ObjectMapper mapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = CalendarDatePgSupport.mockMvc(webApplicationContext);
    }

    @Test
    @DisplayName("managementOpenedAt2200BuenosAiresOnAUtcServerStartsOnThatOfficeDay")
    void managementOpenedAt2200BuenosAiresOnAUtcServerStartsOnThatOfficeDay() throws Exception {
        TimeZone previous = CalendarDatePgSupport.enterZone("UTC", dataSource);
        try {
            JsonNode created = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/managements", """
                    {"number": %d, "heading": "Office day", "managementStatusId": 1}
                    """.formatted(CalendarDatePgSupport.nextId() % 1_000_000));
            int id = created.path("idManagement").asInt();
            String stored = CalendarDatePgSupport.sqlDay(jdbcTemplate, "deed_managements", "start_date", "id", id);
            assertThat(stored)
                    .as("start date at 22:00 Buenos Aires with the server in UTC")
                    .isEqualTo("2026-06-16");
            assertThat(CalendarDatePgSupport.calendarDay(created.path("dateStart").asText()))
                    .isEqualTo("2026-06-16");
        } finally {
            CalendarDatePgSupport.leaveZone(previous, dataSource);
        }
    }

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        ClockPort fixedClockPort() {
            return () -> Instant.parse("2026-06-17T01:00:00Z");
        }
    }
}
