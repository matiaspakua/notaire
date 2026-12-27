package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Issue #2617, scenario 4: a date with a time or a zone, an impossible day, a
 * local form, a number or an array is refused with 400 naming the field, and
 * the row stays unchanged. The 400 does not echo the value or a parser name.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Unreadable calendar dates are refused and nothing is saved (#2617)")
class CalendarDateRejectionPgIntegrationTest extends BaseIntegrationTest {

    private static final List<String> BAD_JSON_VALUES = List.of(
            "\"2026-06-16T00:00:00Z\"",
            "\"2026-06-16T22:00-03:00\"",
            "\"2026-02-30\"",
            "\"16/06/2026\"",
            "20260616",
            "[2026,6,16]");

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper mapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = CalendarDatePgSupport.mockMvc(webApplicationContext);
    }

    @Test
    @DisplayName("deedDateWithATimeOrAnImpossibleDayIsRejectedAndTheDeedIsNotStored")
    void deedDateWithATimeOrAnImpossibleDayIsRejectedAndTheDeedIsNotStored() throws Exception {
        for (String bad : BAD_JSON_VALUES) {
            int before = count("deeds");
            MvcResult result = mockMvc.perform(post("/api/v1/deeds")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"number": %d, "body": "bad date", "status": "Sin Firmar",
                                     "dateDeedrecording": %s}
                                    """.formatted(CalendarDatePgSupport.nextId(), bad)))
                    .andExpect(status().isBadRequest())
                    .andReturn();
            String body = result.getResponse().getContentAsString();
            assertThat(body).contains("dateDeedrecording");
            assertThat(body).doesNotContain("2026-06-16T00:00:00Z");
            assertThat(body).doesNotContain("DateTimeParseException");
            assertThat(body).doesNotContain("com.fasterxml");
            assertThat(body).doesNotContain("tools.jackson");
            assertThat(count("deeds")).isEqualTo(before);
        }
    }

    @Test
    @DisplayName("personBudgetPaymentSubstitutionAndManagementRejectATimedDate")
    void personBudgetPaymentSubstitutionAndManagementRejectATimedDate() throws Exception {
        assertRejected("/api/v1/people", "birthDate", """
                {"firstName": "Bad", "lastName": "LocalDate", "identificationNumber": "B%d",
                 "isClient": true, "birthDate": %s}
                """.formatted(CalendarDatePgSupport.nextId(), "\"2026-06-16T00:00:00Z\""), "people");
        int personId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Bud", "lastName": "Get", "identificationNumber": "G%d", "isClient": true}
                """.formatted(CalendarDatePgSupport.nextId())).path("personId").asInt();
        assertRejected("/api/v1/budgets", "date", """
                {"person": {"personId": %d}, "date": %s, "heading": "Bad", "status": "PENDIENTE", "propertyAmount": 1}
                """.formatted(personId, "\"2026-02-30\""), "budgets");
        assertRejected("/api/v1/managements", "dateStart", """
                {"heading": "Bad", "dateStart": %s, "managementStatusId": 1}
                """.formatted("\"16/06/2026\""), "deed_managements");
        int substituted = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Sub", "lastName": "A", "identificationNumber": "A%d",
                 "isClient": false, "notaryRegistrationNumber": %d}
                """.formatted(CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId() % 10000))
                .path("personId").asInt();
        int substitute = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Sub", "lastName": "B", "identificationNumber": "B%d",
                 "isClient": false, "notaryRegistrationNumber": %d}
                """.formatted(CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId() % 10000))
                .path("personId").asInt();
        assertRejected("/api/v1/substitutions", "dateStart", """
                {"dateStart": %s, "dateEnd": "2026-06-16",
                 "substitutedPersonId": %d, "substitutePersonId": %d}
                """.formatted("\"2026-06-16T22:00-03:00\"", substituted, substitute), "substitutions");
    }

    @Test
    @DisplayName("paymentDateQueryRejectsATimeAZoneAndAnImpossibleDay")
    void paymentDateQueryRejectsATimeAZoneAndAnImpossibleDay() throws Exception {
        for (String bad : List.of("2026-06-16T00:00:00Z", "2026-06-16T22:00-03:00", "2026-02-30", "16/06/2026")) {
            MvcResult result = mockMvc.perform(get("/api/v1/payments/date")
                            .param("startDate", bad)
                            .param("endDate", "2026-06-16"))
                    .andExpect(status().isBadRequest())
                    .andReturn();
            assertThat(result.getResponse().getContentAsString()).contains("startDate");
        }
    }

    private void assertRejected(String url, String field, String body, String table) throws Exception {
        int before = count(table);
        MvcResult result = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertThat(result.getResponse().getContentAsString()).contains(field);
        assertThat(count(table)).isEqualTo(before);
    }

    private int count(String table) {
        Integer n = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return n == null ? 0 : n;
    }
}
