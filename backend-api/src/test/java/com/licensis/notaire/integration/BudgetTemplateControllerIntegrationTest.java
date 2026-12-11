package com.licensis.notaire.integration;


import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licensis.notaire.business.Concept;
import com.licensis.notaire.business.BudgetTemplate;
import com.licensis.notaire.business.BudgetTemplatePK;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.repository.ConceptRepository;
import com.licensis.notaire.repository.BudgetTemplateRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@RequirementCoverage({"CU39", "CU49"})
@SpringBootTest
@ActiveProfiles("test-h2")
@DisplayName("Budget — load items from the template of the type of procedure (CU39)")
class BudgetTemplateControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;

    @Autowired
    private ConceptRepository conceptRepository;

    @Autowired
    private BudgetTemplateRepository budgetTemplateRepository;

    private MockMvc mockMvc;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private Integer createPerson() throws Exception {
        String body = """
                {"firstName": "Client", "lastName": "Template IT", "identificationNumber": "%s",
                 "isClient": true, "identificationType": {"idIdentificationType": 1}}
                """.formatted("60" + (System.nanoTime() % 1000000));
        MvcResult result = mockMvc.perform(post("/api/v1/people")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("personId").asInt();
    }

    private Integer createBudget(Integer clientId) throws Exception {
        String body = """
                {"number": %d, "date": "2026-01-01", "heading": "Budget Template IT",
                 "status": "PENDIENTE", "amount": 1000.00, "person": {"personId": %d}}
                """.formatted((int) (System.nanoTime() % 100000), clientId);
        MvcResult result = mockMvc.perform(post("/api/v1/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("idBudget").asInt();
    }

    private ProcedureType createProcedureTypeWithTemplate(String conceptName, java.math.BigDecimal value, int percentage) {
        ProcedureType procedureType = new ProcedureType();
        procedureType.setName("Procedure template IT " + System.nanoTime());
        procedureTypeRepository.save(procedureType);

        Concept concept = new Concept();
        concept.setName(conceptName);
        concept.setValue(value);
        concept.setPercentage(percentage);
        conceptRepository.save(concept);

        BudgetTemplate template = new BudgetTemplate();
        template.setBudgetTemplatePK(
                new BudgetTemplatePK(procedureType.getIdProcedureType(), concept.getIdConcept()));
        template.setProcedureType(procedureType);
        template.setConcept(concept);
        budgetTemplateRepository.save(template);

        return procedureType;
    }

    @Test
    @DisplayName("Should load budget items from the type of procedure's template")
    void shouldLoadItemsFromTemplate() throws Exception {
        Integer clientId = createPerson();
        Integer budgetId = createBudget(clientId);
        ProcedureType procedureType = createProcedureTypeWithTemplate("Honorarios IT", new java.math.BigDecimal("1500"), 10);

        mockMvc.perform(post("/api/v1/budgets/" + budgetId + "/items-from-template")
                        .param("procedureTypeId", procedureType.getIdProcedureType().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Honorarios IT"))
                .andExpect(jsonPath("$[0].value").value(1500.0));
    }

    @Test
    @DisplayName("Should return 400 when the type of procedure has not template configured")
    void shouldRejectWhenNoTemplateConfigured() throws Exception {
        Integer clientId = createPerson();
        Integer budgetId = createBudget(clientId);

        ProcedureType typeWithoutTemplate = new ProcedureType();
        typeWithoutTemplate.setName("Procedure type without template IT " + System.nanoTime());
        procedureTypeRepository.save(typeWithoutTemplate);

        mockMvc.perform(post("/api/v1/budgets/" + budgetId + "/items-from-template")
                        .param("procedureTypeId", typeWithoutTemplate.getIdProcedureType().toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 404 when the budget does not exist")
    void shouldReturnNotFoundForUnknownBudget() throws Exception {
        ProcedureType procedureType = createProcedureTypeWithTemplate("Stamp duty IT", new java.math.BigDecimal("500"), 0);

        mockMvc.perform(post("/api/v1/budgets/999999/items-from-template")
                        .param("procedureTypeId", procedureType.getIdProcedureType().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE should remove the budget template row and answer 204 No Content (CU49, #1315)")
    void shouldPersistBudgetTemplateDeletion() throws Exception {
        ProcedureType procedureType = createProcedureTypeWithTemplate("Delete IT", new java.math.BigDecimal("100"), 0);
        Integer idProcedureType = procedureType.getIdProcedureType();
        Integer idConcept = budgetTemplateRepository.findByProcedureTypeIdProcedureType(idProcedureType)
                .get(0).getBudgetTemplatePK().getFkIdConcept();

        mockMvc.perform(delete("/api/v1/budget-templates/procedure-types/" + idProcedureType
                        + "/concept/" + idConcept))
                .andExpect(status().isNoContent());

        assertThat(budgetTemplateRepository.findByProcedureTypeIdProcedureType(idProcedureType)).isEmpty();
    }
}
