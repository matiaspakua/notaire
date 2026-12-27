package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.TimeZone;

import javax.sql.DataSource;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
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
 * Issue #2617, scenario 7: on a Buenos Aires server a deed dated the first or
 * the last day of June belongs to June, not to May or July, in CU25 and CU50.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Sworn statements use calendar days in Buenos Aires (#2617)")
class SwornStatementCalendarDaysPgIntegrationTest extends BaseIntegrationTest {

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
    @DisplayName("deedDated20260601IsInJuneAndNotInMay")
    void deedDated20260601IsInJuneAndNotInMay() throws Exception {
        assertMonthEdges("2026-06-01", 261701);
    }

    @Test
    @DisplayName("deedDated20260630IsInJuneAndNotInJuly")
    void deedDated20260630IsInJuneAndNotInJuly() throws Exception {
        assertMonthEdges("2026-06-30", 261730);
    }

    private void assertMonthEdges(String day, int number) throws Exception {
        TimeZone previous = CalendarDatePgSupport.enterZone("America/Argentina/Buenos_Aires", dataSource);
        try {
            JsonNode deed = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/deeds", """
                    {"number": %d, "body": "Sworn statement %s", "status": "Firmada",
                     "dateDeedrecording": "%s"}
                    """.formatted(number, day, day));
            int deedId = deed.path("idDeed").asInt();
            int notaryId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/people", """
                    {"firstName": "Not", "lastName": "Sworn", "identificationNumber": "S%d",
                     "isClient": false, "notaryRegistrationNumber": %d}
                    """.formatted(CalendarDatePgSupport.nextId(), CalendarDatePgSupport.nextId() % 10000))
                    .path("personId").asInt();
            int typeId = CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/folio-types", """
                    {"name": "Protocol %d", "enabled": true, "isAuxiliary": false}
                    """.formatted(number)).path("idFolioType").asInt();
            CalendarDatePgSupport.postCreated(mockMvc, mapper, "/api/v1/folios", """
                    {"number": %d, "year": 2026, "status": "Utilizado",
                     "typeFolioId": %d, "notaryId": %d, "deedId": %d}
                    """.formatted(number, typeId, notaryId, deedId));

            String june25 = pdf("/api/v1/reports/monthly-sworn-statement", 2026, 6);
            String may25 = pdf("/api/v1/reports/monthly-sworn-statement", 2026, 5);
            String july25 = pdf("/api/v1/reports/monthly-sworn-statement", 2026, 7);
            String june50 = pdf("/api/v1/reports/tax-sworn-statement", 2026, 6);
            String may50 = pdf("/api/v1/reports/tax-sworn-statement", 2026, 5);
            String july50 = pdf("/api/v1/reports/tax-sworn-statement", 2026, 7);

            assertThat(june25).contains(String.valueOf(number));
            assertThat(june50).contains(String.valueOf(number));
            if (day.endsWith("-01")) {
                assertThat(may25).doesNotContain(String.valueOf(number));
                assertThat(may50).doesNotContain(String.valueOf(number));
            } else {
                assertThat(july25).doesNotContain(String.valueOf(number));
                assertThat(july50).doesNotContain(String.valueOf(number));
            }
        } finally {
            CalendarDatePgSupport.leaveZone(previous, dataSource);
        }
    }

    private String pdf(String url, int year, int month) throws Exception {
        MvcResult result = mockMvc.perform(get(url).param("year", String.valueOf(year)).param("month", String.valueOf(month)))
                .andExpect(status().isOk())
                .andReturn();
        try (PDDocument document = Loader.loadPDF(result.getResponse().getContentAsByteArray())) {
            return new PDFTextStripper().getText(document);
        }
    }
}
