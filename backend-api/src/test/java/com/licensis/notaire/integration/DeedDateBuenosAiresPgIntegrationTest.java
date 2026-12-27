package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.TimeZone;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Issue #2617, scenario 1: a deed dated 2026-06-16 saved with the JVM in
 * America/Argentina/Buenos_Aires is stored and returned as that same day.
 * The stored day is read as text by SQL, never through a Java date.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Deed date 2026-06-16 stays that day on a Buenos Aires server (#2617)")
class DeedDateBuenosAiresPgIntegrationTest extends BaseIntegrationTest {

    private static final String ZONE = "America/Argentina/Buenos_Aires";
    private static final String TYPED_DAY = "2026-06-16";

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    private final ObjectMapper mapper = new ObjectMapper();
    private MockMvc mockMvc;
    private TimeZone previousZone;

    @BeforeEach
    void setBuenosAiresAndDropPooledConnections() {
        previousZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone(ZONE));
        dropPooledConnections();
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @AfterEach
    void restoreZone() {
        TimeZone.setDefault(previousZone);
        dropPooledConnections();
    }

    @Test
    @DisplayName("deedDated20260616IsStoredAndReturnedAs20260616InBuenosAires")
    void deedDated20260616IsStoredAndReturnedAs20260616InBuenosAires() throws Exception {
        int number = (int) (System.nanoTime() % 1_000_000);
        String body = """
                {
                  "number": %d,
                  "body": "Deed date calendar day #2617",
                  "status": "Sin Firmar",
                  "dateDeedrecording": "%s"
                }
                """.formatted(number, TYPED_DAY);

        MvcResult created = mockMvc.perform(post("/api/v1/deeds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode createdJson = mapper.readTree(created.getResponse().getContentAsString());
        int id = createdJson.path("idDeed").asInt();

        String stored = jdbcTemplate.queryForObject(
                "SELECT CAST(deed_date AS VARCHAR) FROM deeds WHERE id = ?",
                String.class,
                id);
        assertThat(stored)
                .as("database deed_date for a deed typed %s with the server in %s", TYPED_DAY, ZONE)
                .isEqualTo(TYPED_DAY);

        MvcResult fetched = mockMvc.perform(get("/api/v1/deeds/" + id))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode api = mapper.readTree(fetched.getResponse().getContentAsString());
        assertThat(calendarDay(api.path("dateDeedrecording").asText()))
                .as("API dateDeedrecording")
                .isEqualTo(TYPED_DAY);
        assertThat(calendarDay(createdJson.path("dateDeedrecording").asText()))
                .as("create response dateDeedrecording")
                .isEqualTo(TYPED_DAY);
    }

    private void dropPooledConnections() {
        if (dataSource instanceof HikariDataSource hikari && hikari.getHikariPoolMXBean() != null) {
            hikari.getHikariPoolMXBean().softEvictConnections();
        }
    }

    /** The calendar day of a yyyy-MM-dd value or of an ISO instant prefix. */
    static String calendarDay(String value) {
        if (value == null || value.length() < 10) {
            return value;
        }
        return value.substring(0, 10);
    }
}
