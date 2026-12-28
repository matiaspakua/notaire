package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.business.BudgetTemplate;
import com.licensis.notaire.business.BudgetTemplatePK;
import com.licensis.notaire.business.Concept;
import com.licensis.notaire.business.Item;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.repository.BudgetTemplateRepository;
import com.licensis.notaire.repository.ConceptRepository;
import com.licensis.notaire.repository.ItemRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Agreed-budget item lock on H2 so {@code mvn test} fails before the rule exists.
 * Issue #2616, scenarios 7, 8 and 9.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Agreed budget items stay fixed on PostgreSQL (#2616)")
class AgreedBudgetItemsPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;
    @Autowired
    private ConceptRepository conceptRepository;
    @Autowired
    private BudgetTemplateRepository templateRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"APROBADO", "FACTURADO"})
    @DisplayName("everyItemPathOnAnAgreedBudgetAnswers409AndLeavesTheTotal")
    void everyItemPathOnAnAgreedBudgetAnswers409AndLeavesTheTotal(String status) throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26ag" + status.charAt(0) + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int otherId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "100", 0, "NORMAL");
        BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, status, "100");
        BigDecimal total = BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue();

        assertRefused(mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Added","value":10,"percentage":0,"type":"NORMAL","budgetId":%d}
                        """.formatted(budgetId))).andReturn());
        assertRefused(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "80", 0, "NORMAL", "n", "r"));
        assertRefused(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "100", 10, "NORMAL", "n", "r"));
        assertRefused(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "100", 0, "DESCUENTO", "n", "r"));
        assertRefused(BudgetMoneyHttp.putItem(mockMvc, itemId, otherId, "Fee", "100", 0, "NORMAL", "n", "r"));
        int incoming = BudgetMoneyHttp.createItem(mockMvc, otherId, "Move", "5", 0, "NORMAL");
        assertRefused(BudgetMoneyHttp.putItem(mockMvc, incoming, budgetId, "Move", "5", 0, "NORMAL", "n", "r"));
        assertRefused(BudgetMoneyHttp.deleteItem(mockMvc, itemId));

        int typeId = seedTemplate();
        assertRefused(mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/budgets/" + budgetId + "/items-from-template")
                .param("procedureTypeId", String.valueOf(typeId))).andReturn());
        Item catalog = new Item(null, "Catalog", new BigDecimal("25"));
        catalog.setPercentage(0);
        catalog = itemRepository.save(catalog);
        assertRefused(mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/budgets/" + budgetId + "/items-from-catalog")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idItems\":[%d]}".formatted(catalog.getIdItem()))).andReturn());

        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue())
                .isEqualByComparingTo(total);
    }

    @ParameterizedTest
    @ValueSource(strings = {"APROBADO", "FACTURADO"})
    @DisplayName("noteNameAndReasonStayEditableOnAnAgreedBudget")
    void noteNameAndReasonStayEditableOnAnAgreedBudget(String status) throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26nt" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "100", 0, "NORMAL");
        BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, status, "100");

        MvcResult edit = BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee renamed", "100", 0, "NORMAL",
                "only the note", "only the reason");
        assertThat(edit.getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue())
                .isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("reopeningChangingAndApprovingAgainFixesTheNewTotal")
    void reopeningChangingAndApprovingAgainFixesTheNewTotal() throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26ro" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "100", 0, "NORMAL");
        BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, "APROBADO", "100");

        assertThat(BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, "PENDIENTE", "100")
                .getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "150", 0, "NORMAL", "n", "r")
                .getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, "APROBADO", "100")
                .getResponse().getStatus()).isEqualTo(200);

        assertRefused(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "180", 0, "NORMAL", "n", "r"));
        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue())
                .isEqualByComparingTo("150");
    }

    @Test
    @DisplayName("putWithoutAStatusKeepsAnAgreedBudgetLocked")
    void putWithoutAStatusKeepsAnAgreedBudgetLocked() throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26ns" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "100", 0, "NORMAL");
        BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, "APROBADO", "100");

        MvcResult omitted = BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, null, "100");
        assertThat(omitted.getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.budget(mockMvc, budgetId).get("status").asText()).isEqualTo("APROBADO");
        assertRefused(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "80", 0, "NORMAL", "n", "r"));
    }

    private int seedTemplate() {
        ProcedureType type = new ProcedureType();
        type.setName("Template money " + System.nanoTime());
        type.setEnabled(true);
        type.setIsArchived(false);
        type.setIsRegistered(false);
        type.setAssociatesProperties(false);
        type = procedureTypeRepository.save(type);
        Concept concept = new Concept();
        concept.setName("Honorarios money");
        concept.setValue(new BigDecimal("40"));
        concept.setPercentage(0);
        concept = conceptRepository.save(concept);
        BudgetTemplate template = new BudgetTemplate();
        template.setBudgetTemplatePK(new BudgetTemplatePK(type.getIdProcedureType(), concept.getIdConcept()));
        template.setProcedureType(type);
        template.setConcept(concept);
        templateRepository.save(template);
        return type.getIdProcedureType();
    }

    private static void assertRefused(MvcResult result) {
        assertThat(result.getResponse().getStatus()).isEqualTo(409);
    }
}
