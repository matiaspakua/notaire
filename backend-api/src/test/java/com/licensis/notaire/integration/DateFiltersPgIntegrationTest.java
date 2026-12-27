package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.TimeZone;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Issue #2617, scenario 8: a payment date range includes its first and last day
 * and no day outside it, in Buenos Aires, UTC, Madrid and UTC+14.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Payment date filters keep the first and last day (#2617)")
class DateFiltersPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private DataSource dataSource;

    private final ObjectMapper mapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = CalendarDatePgSupport.mockMvc(webApplicationContext);
    }

    @Test
    @DisplayName("paymentRangeIncludesTheFirstAndLastDayAndNoDayOutside")
    void paymentRangeIncludesTheFirstAndLastDayAndNoDayOutside() throws Exception {
        for (String zone : CalendarDatePgSupport.ZONES) {
            TimeZone previous = CalendarDatePgSupport.enterZone(zone, dataSource);
            try {
                int personId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                        {"firstName": "Pay", "lastName": "Range", "identificationNumber": "P%d", "isClient": true}
                        """.formatted(CalendarDatePgSupport.nextId())).path("personId").asInt();
                int budgetId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/budgets", """
                        {"person": {"personId": %d}, "date": "2026-06-01", "heading": "Range",
                         "status": "PENDIENTE", "propertyAmount": 100000}
                        """.formatted(personId)).path("idBudget").asInt();

                int before = pay(budgetId, "2026-06-09");
                int first = pay(budgetId, "2026-06-10");
                int inside = pay(budgetId, "2026-06-15");
                int last = pay(budgetId, "2026-06-20");
                int after = pay(budgetId, "2026-06-21");

                MvcResult result = mockMvc.perform(get("/api/v1/payments/date")
                                .param("startDate", "2026-06-10")
                                .param("endDate", "2026-06-20"))
                        .andExpect(status().isOk())
                        .andReturn();
                JsonNode rows = mapper.readTree(result.getResponse().getContentAsString());
                java.util.Set<Integer> ids = new java.util.HashSet<>();
                for (JsonNode row : rows) {
                    ids.add(row.path("idPayment").asInt());
                }
                assertThat(ids).as(zone).contains(first, inside, last);
                assertThat(ids).as(zone).doesNotContain(before, after);
            } finally {
                CalendarDatePgSupport.leaveZone(previous, dataSource);
            }
        }
    }

    @Test
    @DisplayName("substitutionUpcomingExpirationAndProtocolIndexKeepCalendarDaysInBuenosAires")
    void substitutionUpcomingExpirationAndProtocolIndexKeepCalendarDaysInBuenosAires() throws Exception {
        TimeZone previous = CalendarDatePgSupport.enterZone("America/Argentina/Buenos_Aires", dataSource);
        try {
            int substituted = notary("Titular");
            int substitute = notary("Suplente");
            JsonNode substitution = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/substitutions", """
                    {"dateStart": "2026-06-10", "dateEnd": "2026-06-20",
                     "substitutedPersonId": %d, "substitutePersonId": %d}
                    """.formatted(substituted, substitute));
            int substitutionId = substitution.path("idSubstitution").asInt();
            assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "substitutions", "start_date", "id", substitutionId))
                    .isEqualTo("2026-06-10");
            assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "substitutions", "end_date", "id", substitutionId))
                    .isEqualTo("2026-06-20");

            java.time.LocalDate officeToday = java.time.LocalDate.now(java.time.ZoneId.of("America/Argentina/Buenos_Aires"));
            int procedureId = procedure();
            int dueToday = document(procedureId, officeToday.minusDays(30).toString());
            int dueYesterday = document(procedureId, officeToday.minusDays(31).toString());
            MvcResult upcoming = mockMvc.perform(get("/api/v1/submitted-documents/upcoming-expirations").param("days", "1"))
                    .andExpect(status().isOk())
                    .andReturn();
            String body = upcoming.getResponse().getContentAsString();
            assertThat(body).contains(String.valueOf(dueToday));
            assertThat(body).doesNotContain("\"idSubmittedDocument\":" + dueYesterday);

            int number = 261780;
            int deedId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/deeds", """
                    {"number": %d, "body": "Index book edge", "status": "Firmada",
                     "dateDeedrecording": "2026-01-01"}
                    """.formatted(number)).path("idDeed").asInt();
            int typeId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/folio-types", """
                    {"name": "Protocol %d", "enabled": true, "isAuxiliary": false}
                    """.formatted(number)).path("idFolioType").asInt();
            CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/folios", """
                    {"number": %d, "year": 2026, "status": "Utilizado",
                     "typeFolioId": %d, "notaryId": %d, "deedId": %d}
                    """.formatted(number, typeId, substitute, deedId));
            int budgetId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/budgets", """
                    {"person": {"personId": %d}, "date": "2026-01-01", "heading": "Index book edge",
                     "status": "PENDIENTE", "propertyAmount": 100000}
                    """.formatted(substituted)).path("idBudget").asInt();
            CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/procedures", """
                    {"idProcedureType": 1, "idDeed": %d, "idBudget": %d}
                    """.formatted(deedId, budgetId));
            assertThat(pdf("/api/v1/reports/index-book", 2026)).contains(String.valueOf(number));
            assertThat(pdf("/api/v1/reports/index-book", 2025)).doesNotContain(String.valueOf(number));
        } finally {
            CalendarDatePgSupport.leaveZone(previous, dataSource);
        }
    }

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    private int notary(String lastName) throws Exception {
        return CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Not", "lastName": "%s", "identificationNumber": "N%d",
                 "isClient": false, "notaryRegistrationNumber": %d}
                """.formatted(lastName, CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId() % 10000))
                .path("personId").asInt();
    }

    private int procedure() throws Exception {
        return CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/procedures", """
                {"idProcedureType": 1}
                """).path("idProcedure").asInt();
    }

    private int document(int procedureId, String entryDay) throws Exception {
        return CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/submitted-documents", """
                {"typeId": 1, "date": "%s", "delivered": false, "procedureId": %d, "name": "Due"}
                """.formatted(entryDay, procedureId)).path("idSubmittedDocument").asInt();
    }

    private String pdf(String url, int year) throws Exception {
        MvcResult result = mockMvc.perform(get(url).param("year", String.valueOf(year)))
                .andExpect(status().isOk())
                .andReturn();
        try (org.apache.pdfbox.pdmodel.PDDocument document =
                     org.apache.pdfbox.Loader.loadPDF(result.getResponse().getContentAsByteArray())) {
            return new org.apache.pdfbox.text.PDFTextStripper().getText(document);
        }
    }

    private int pay(int budgetId, String day) throws Exception {
        return CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/payments", """
                {"idBudget": %d, "amount": 10, "date": "%s", "paymentMethod": "EFECTIVO"}
                """.formatted(budgetId, day)).path("idPayment").asInt();
    }
}
