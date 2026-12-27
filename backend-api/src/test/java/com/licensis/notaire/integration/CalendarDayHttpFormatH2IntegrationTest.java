package com.licensis.notaire.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Testimony;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.TestimonyRepository;
import com.licensis.notaire.testing.CalendarDayObjectMapper;

/**
 * The running application writes and reads a calendar day as {@code yyyy-MM-dd} (#2617).
 */
@DisplayName("Running application writes and reads yyyy-MM-dd (#2617)")
class CalendarDayHttpFormatH2IntegrationTest extends ServiceIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private DeedRepository deedRepository;

    @Autowired
    private TestimonyRepository testimonyRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("runningApplicationWritesAndReadsTheSameCalendarDay")
    void runningApplicationWritesAndReadsTheSameCalendarDay() throws Exception {
        Testimony testimony = createTestimony();
        String body = """
                {
                  "number": 2617,
                  "datePrinting": "2026-06-16",
                  "testimonyId": %d
                }
                """.formatted(testimony.getIdTestimony());

        MvcResult created = mockMvc.perform(post("/api/v1/copies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.datePrinting").value("2026-06-16"))
                .andReturn();

        JsonNode json = CalendarDayObjectMapper.create().readTree(created.getResponse().getContentAsString());
        int id = json.get("idCopy").asInt();

        mockMvc.perform(get("/api/v1/copies/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datePrinting").value("2026-06-16"));

        mockMvc.perform(post("/api/v1/copies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "number": 2618,
                                  "datePrinting": "2026-06-16T00:00:00Z",
                                  "testimonyId": %d
                                }
                                """.formatted(testimony.getIdTestimony())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("datePrinting: is not a calendar day"));
    }

    private Testimony createTestimony() {
        Deed deed = new Deed();
        deed.setNumber((int) (System.currentTimeMillis() % 1_000_000));
        deed.setDateDeedrecording(LocalDate.of(2026, 6, 16));
        deed.setStatus("Firmada");
        deed = deedRepository.save(deed);

        Testimony testimony = new Testimony();
        testimony.setNumber((int) (System.currentTimeMillis() % 1_000_000));
        testimony.setFkIdDeed(deed);
        return testimonyRepository.save(testimony);
    }
}
