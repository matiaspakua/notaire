package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.TimeZone;

import javax.sql.DataSource;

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
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.business.BusinessConstants;

/**
 * Issue #2617, scenarios 2 and 3: each of the 26 DATE columns keeps the typed
 * day in Buenos Aires, UTC, Madrid and UTC+14, including 2024-02-29 and
 * 2008-10-19. Optional dates left empty stay empty.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Calendar dates round-trip on PostgreSQL in four zones (#2617)")
class CalendarDatesRoundTripPgIntegrationTest extends BaseIntegrationTest {

    static final List<String> DATE_COLUMNS = List.of(
            "deeds.deed_date",
            "deeds.registration_date",
            "people.birth_date",
            "deed_managements.start_date",
            "history.event_date",
            "budgets.budget_date",
            "submitted_documents.entry_date",
            "submitted_documents.exit_date",
            "submitted_documents.due_date",
            "submitted_documents.payment_date",
            "submitted_documents.released_date",
            "testimonies.registration_date",
            "testimonies.pickup_date",
            "testimonies.book_entry_date",
            "copies.print_date",
            "copies.pickup_date",
            "testimony_movements.entry_date",
            "testimony_movements.exit_date",
            "testimony_movements.registration_date",
            "payments.payment_date",
            "substitutions.start_date",
            "substitutions.end_date",
            "registration_drafts.generation_date",
            "registration_drafts.submission_date",
            "registration_drafts.reception_date",
            "registration_drafts.correction_date");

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
    @DisplayName("theColumnListMatchesTheDateColumnsOfTheMigratedSchema")
    void theColumnListMatchesTheDateColumnsOfTheMigratedSchema() {
        List<String> schema = jdbcTemplate.query(
                """
                SELECT table_name || '.' || column_name
                FROM information_schema.columns
                WHERE table_schema = 'public' AND data_type = 'date'
                ORDER BY 1
                """,
                (rs, row) -> rs.getString(1));
        assertThat(schema).containsExactlyInAnyOrderElementsOf(DATE_COLUMNS);
        assertThat(DATE_COLUMNS).hasSize(26);
    }

    @Test
    @DisplayName("everyDateKeepsTheTypedDayInFourZones")
    void everyDateKeepsTheTypedDayInFourZones() throws Exception {
        for (String zone : CalendarDatePgSupport.ZONES) {
            TimeZone previous = CalendarDatePgSupport.enterZone(zone, dataSource);
            try {
                for (String day : CalendarDatePgSupport.DAYS) {
                    roundTrip(zone, day);
                }
            } finally {
                CalendarDatePgSupport.leaveZone(previous, dataSource);
            }
        }
    }

    @Test
    @DisplayName("optionalDatesLeftEmptyStayEmpty")
    void optionalDatesLeftEmptyStayEmpty() throws Exception {
        TimeZone previous = CalendarDatePgSupport.enterZone("America/Argentina/Buenos_Aires", dataSource);
        try {
            int number = CalendarDatePgSupport.nextId();
            JsonNode absent = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/deeds", """
                    {"number": %d, "body": "optional absent", "status": "Sin Firmar",
                     "dateDeedrecording": "2026-06-16"}
                    """.formatted(number));
            assertEmpty(absent.path("idDeed").asInt(), "deeds", "registration_date", "id",
                    absent.path("dateRegistration"));

            JsonNode asNull = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/deeds", """
                    {"number": %d, "body": "optional null", "status": "Sin Firmar",
                     "dateDeedrecording": "2026-06-16", "dateRegistration": null}
                    """.formatted(CalendarDatePgSupport.nextId()));
            assertEmpty(asNull.path("idDeed").asInt(), "deeds", "registration_date", "id",
                    asNull.path("dateRegistration"));

            mockMvc.perform(post("/api/v1/deeds")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"number": %d, "body": "optional empty", "status": "Sin Firmar",
                                     "dateDeedrecording": "2026-06-16", "dateRegistration": ""}
                                    """.formatted(CalendarDatePgSupport.nextId())))
                    .andExpect(status().isCreated());
            Integer emptyId = jdbcTemplate.queryForObject(
                    "SELECT id FROM deeds WHERE body = 'optional empty'", Integer.class);
            assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "deeds", "registration_date", "id", emptyId))
                    .isNull();
        } finally {
            CalendarDatePgSupport.leaveZone(previous, dataSource);
        }
    }

    private void roundTrip(String zone, String day) throws Exception {
        int deedNumber = CalendarDatePgSupport.nextId();
        JsonNode deed = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/deeds", """
                {"number": %d, "body": "round trip", "status": "Firmada",
                 "dateDeedrecording": "%s", "dateRegistration": "%s"}
                """.formatted(deedNumber, day, day));
        int deedId = deed.path("idDeed").asInt();
        assertDay(zone, day, "deeds", "deed_date", "id", deedId, deed.path("dateDeedrecording"));
        assertDay(zone, day, "deeds", "registration_date", "id", deedId, deed.path("dateRegistration"));

        JsonNode person = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Cal", "lastName": "Day", "identificationNumber": "C%d",
                 "isClient": true, "birthDate": "%s"}
                """.formatted(CalendarDatePgSupport.nextId(), day));
        int personId = person.path("personId").asInt();
        assertDay(zone, day, "people", "birth_date", "id", personId, person.path("birthDate"));

        JsonNode budget = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/budgets", """
                {"person": {"personId": %d}, "date": "%s", "heading": "Round trip",
                 "status": "PENDIENTE", "propertyAmount": 100000}
                """.formatted(personId, day));
        int budgetId = budget.path("idBudget").asInt();
        assertDay(zone, day, "budgets", "budget_date", "id", budgetId, budget.path("date"));

        JsonNode payment = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/payments", """
                {"idBudget": %d, "amount": 10, "date": "%s", "paymentMethod": "EFECTIVO"}
                """.formatted(budgetId, day));
        int paymentId = payment.path("idPayment").asInt();
        assertDay(zone, day, "payments", "payment_date", "id", paymentId, payment.path("date"));

        JsonNode notary = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Not", "lastName": "Ary", "identificationNumber": "N%d",
                 "isClient": false, "notaryRegistrationNumber": %d}
                """.formatted(CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId() % 10000));
        JsonNode substitute = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                {"firstName": "Sub", "lastName": "Stitute", "identificationNumber": "S%d",
                 "isClient": false, "notaryRegistrationNumber": %d}
                """.formatted(CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId() % 10000));
        JsonNode substitution = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/substitutions", """
                {"dateStart": "%s", "dateEnd": "%s",
                 "substitutedPersonId": %d, "substitutePersonId": %d}
                """.formatted(day, day, notary.path("personId").asInt(), substitute.path("personId").asInt()));
        int substitutionId = substitution.path("idSubstitution").asInt();
        assertDay(zone, day, "substitutions", "start_date", "id", substitutionId, substitution.path("dateStart"));
        assertDay(zone, day, "substitutions", "end_date", "id", substitutionId, substitution.path("dateEnd"));

        JsonNode management = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/managements", """
                {"number": %d, "heading": "Round trip", "dateStart": "%s",
                 "notaryPersonId": %d, "managementStatusId": 1}
                """.formatted(CalendarDatePgSupport.nextId() % 1_000_000, day, notary.path("personId").asInt()));
        int managementId = management.path("idManagement").asInt();
        assertDay(zone, day, "deed_managements", "start_date", "id", managementId, management.path("dateStart"));

        JsonNode history = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/history", """
                {"date": "%s", "notes": "round trip", "managementStatusId": 1, "managementId": %d}
                """.formatted(day, managementId));
        int historyId = history.path("idHistory").asInt();
        assertDay(zone, day, "history", "event_date", "id", historyId, history.path("date"));

        JsonNode testimony = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/testimonies", """
                {"number": %d, "flagged": false, "deed": {"idDeed": %d, "number": %d}}
                """.formatted(CalendarDatePgSupport.nextId() % 1_000_000, deedId, deedNumber));
        int testimonyId = testimony.path("idTestimony").asInt();
        jdbcTemplate.update(
                """
                UPDATE testimonies
                SET registration_date = DATE '%s', pickup_date = DATE '%s', book_entry_date = DATE '%s'
                WHERE id = ?
                """.formatted(day, day, day),
                testimonyId);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "testimonies", "registration_date", "id", testimonyId))
                .isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "testimonies", "pickup_date", "id", testimonyId))
                .isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "testimonies", "book_entry_date", "id", testimonyId))
                .isEqualTo(day);

        JsonNode copy = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/copies", """
                {"number": %d, "datePrinting": "%s", "dateWithdrawal": "%s", "testimonyId": %d}
                """.formatted(CalendarDatePgSupport.nextId() % 1_000_000, day, day, testimonyId));
        int copyId = copy.path("idCopy").asInt();
        assertDay(zone, day, "copies", "print_date", "id", copyId, copy.path("datePrinting"));
        assertDay(zone, day, "copies", "pickup_date", "id", copyId, copy.path("dateWithdrawal"));

        JsonNode movement = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/testimony-movements", """
                {"testimony": {"idTestimony": %d}, "dateEntry": "%s", "dateExit": "%s",
                 "dateRegistration": "%s"}
                """.formatted(testimonyId, day, day, day));
        int movementId = movement.path("idTestimonyMovement").asInt();
        assertDay(zone, day, "testimony_movements", "entry_date", "id", movementId, movement.path("dateEntry"));
        assertDay(zone, day, "testimony_movements", "exit_date", "id", movementId, movement.path("dateExit"));
        assertDay(zone, day, "testimony_movements", "registration_date", "id", movementId,
                movement.path("dateRegistration"));

        JsonNode procedure = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/procedures", """
                {"idProcedureType": 1, "idDeed": %d, "idManagement": %d}
                """.formatted(deedId, managementId));
        int procedureId = procedure.path("idProcedure").asInt();
        JsonNode document = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/submitted-documents", """
                {"typeId": 1, "date": "%s", "delivered": false, "procedureId": %d, "name": "Round trip",
                 "deliveredBy": "%s"}
                """.formatted(day, procedureId, BusinessConstants.DocumentationExternalEntity));
        int documentId = document.path("idSubmittedDocument").asInt();
        assertDay(zone, day, "submitted_documents", "entry_date", "id", documentId, document.path("date"));

        mockMvc.perform(put("/api/v1/managements/" + managementId + "/external-entity-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateEntry": "%s", "dateExit": "%s", "datePayment": "%s", "dateReleased": "%s",
                                 "flagged": false}
                                """.formatted(day, day, day, day)))
                .andExpect(status().isOk());
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "submitted_documents", "entry_date", "id", documentId))
                .as("%s submitted_documents.entry_date", zone).isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "submitted_documents", "exit_date", "id", documentId))
                .as("%s submitted_documents.exit_date", zone).isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "submitted_documents", "payment_date", "id", documentId))
                .as("%s submitted_documents.payment_date", zone).isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "submitted_documents", "released_date", "id", documentId))
                .as("%s submitted_documents.released_date", zone).isEqualTo(day);
        String due = CalendarDatePgSupport.sqlDay(jdbcTemplate, "submitted_documents", "due_date", "id", documentId);
        assertThat(due)
                .as("%s submitted_documents.due_date is entry day plus the type's 30 days", zone)
                .isEqualTo(java.time.LocalDate.parse(day).plusDays(30).toString());

        int observedDraft = draftOnNewDeed(day, true);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "registration_drafts", "submission_date", "id", observedDraft))
                .as("%s registration_drafts.submission_date", zone).isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "registration_drafts", "correction_date", "id", observedDraft))
                .as("%s registration_drafts.correction_date", zone).isEqualTo(day);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "registration_drafts", "generation_date", "id", observedDraft))
                .as("%s registration_drafts.generation_date is a calendar day", zone)
                .matches("\\d{4}-\\d{2}-\\d{2}");

        int registeredDraft = draftOnNewDeed(day, false);
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, "registration_drafts", "reception_date", "id", registeredDraft))
                .as("%s registration_drafts.reception_date", zone).isEqualTo(day);
    }

    /** A signed deed with a property, then a draft that is submitted and either observed or registered. */
    private int draftOnNewDeed(String day, boolean observe) throws Exception {
        int deedNumber = CalendarDatePgSupport.nextId();
        JsonNode deed = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/deeds", """
                {"number": %d, "body": "draft deed", "status": "Firmada", "dateDeedrecording": "%s"}
                """.formatted(deedNumber, day));
        int deedId = deed.path("idDeed").asInt();
        JsonNode property = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/properties", """
                {"cadastralDesignation": "NC-%d", "address": "Round trip",
                 "fiscalAppraisal": 100000, "registrationNumber": "MAT-%d",
                 "volumeFolioLandRecord": "Volume 1 Folio 2",
                 "boundaries": "North, South, East, West"}
                """.formatted(CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId()));
        mockMvc.perform(post("/api/v1/procedures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idProcedureType": 1, "idDeed": %d, "idProperty": %d}
                                """.formatted(deedId, property.path("idProperty").asInt())))
                .andExpect(status().isCreated());
        JsonNode draft = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/registration-drafts",
                "{\"idDeed\": %d}".formatted(deedId));
        int draftId = draft.path("idRegistrationDraft").asInt();
        mockMvc.perform(put("/api/v1/registration-drafts/" + draftId + "/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateSubmission\": \"%s\", \"registryEntryNumber\": \"E-1\"}".formatted(day)))
                .andExpect(status().isOk());
        if (observe) {
            mockMvc.perform(put("/api/v1/registration-drafts/" + draftId + "/observe")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"registryNotes\": \"fix\", \"dateCorrection\": \"%s\"}".formatted(day)))
                    .andExpect(status().isOk());
        } else {
            mockMvc.perform(put("/api/v1/registration-drafts/" + draftId + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"dateReception\": \"%s\", \"finalRegistrationNumber\": \"R-1\"}".formatted(day)))
                    .andExpect(status().isOk());
        }
        return draftId;
    }

    private void assertDay(String zone, String day, String table, String column, String idColumn, int id,
            JsonNode apiValue) {
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, table, column, idColumn, id))
                .as("%s %s.%s stored day", zone, table, column)
                .isEqualTo(day);
        if (apiValue != null && !apiValue.isMissingNode() && !apiValue.isNull()) {
            assertThat(CalendarDatePgSupport.calendarDay(apiValue.asText()))
                    .as("%s API %s.%s", zone, table, column)
                    .isEqualTo(day);
        }
    }

    private void assertEmpty(int id, String table, String column, String idColumn, JsonNode apiValue) {
        assertThat(CalendarDatePgSupport.sqlDay(jdbcTemplate, table, column, idColumn, id)).isNull();
        assertThat(apiValue.isMissingNode() || apiValue.isNull() || apiValue.asText().isBlank()).isTrue();
    }
}
