package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.adapter.out.persistence.document.DocumentType;
import com.licensis.notaire.adapter.out.persistence.document.DocumentTypeRepository;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusRepository;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.business.BusinessConstants;
import com.licensis.notaire.repository.SubmittedDocumentRepository;
import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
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
 * No write may take a budget's total below what is already paid. Issue #2616,
 * scenarios 11 and 12.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Budget total stays at or above paid on PostgreSQL (#2616)")
class BudgetBelowPaidPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;
    @Autowired
    private DocumentTypeRepository documentTypeRepository;
    @Autowired
    private ManagementStatusRepository managementStatusRepository;
    @Autowired
    private SubmittedDocumentRepository submittedDocumentRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("itemChangeThatWouldTake1000To700With800PaidAnswers409")
    void itemChangeThatWouldTake1000To700With800PaidAnswers409() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, BigDecimal.ZERO, "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "1000", 0, "NORMAL");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "800");

        assertRefusedUnchanged(budgetId, "1000",
                BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "700", 0, "NORMAL", "n", "r"));
        BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "1000", 0, "NORMAL", "n", "r");
        assertRefusedUnchanged(budgetId, "1000",
                BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "1000", 0, "DESCUENTO", "n", "r"));
        BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "1000", 0, "NORMAL", "n", "r");
        assertRefusedUnchanged(budgetId, "1000", BudgetMoneyHttp.deleteItem(mockMvc, itemId));

        int other = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("1000"), "PENDIENTE");
        assertRefusedUnchanged(budgetId, "1000",
                BudgetMoneyHttp.putItem(mockMvc, itemId, other, "Fee", "1000", 0, "NORMAL", "n", "r"));
    }

    @Test
    @DisplayName("droppingAPercentageThatWouldTakeTheTotalBelowPaidAnswers409")
    void droppingAPercentageThatWouldTakeTheTotalBelowPaidAnswers409() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, BigDecimal.ZERO, "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "1000", 10, "RECARGO");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "1050");

        assertRefusedUnchanged(budgetId, "1100",
                BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "1000", 0, "RECARGO", "n", "r"));
    }

    @Test
    @DisplayName("loweringADocumentCostOrUnlinkingAProcedureBelowPaidAnswers409")
    void loweringADocumentCostOrUnlinkingAProcedureBelowPaidAnswers409() throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26dc" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, BigDecimal.ZERO, "PENDIENTE");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "500", 0, "NORMAL");

        int notary = BudgetMoneyHttp.createPerson(mockMvc, "26nt" + (System.nanoTime() % 100000));
        int statusId = managementStatus();
        int typeId = procedureType();
        MvcResult management = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/managements/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"number": %d, "heading": "Money case", "budgetId": %d,
                                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                                """.formatted((int) (System.nanoTime() % 100000), budgetId, notary, statusId, typeId)))
                .andReturn();
        assertThat(management.getResponse().getStatus()).isEqualTo(201);
        int managementId = BudgetMoneyHttp.MAPPER.readTree(management.getResponse().getContentAsString())
                .get("idManagement").asInt();
        var complete = BudgetMoneyHttp.MAPPER.readTree(mockMvc.perform(
                        MockMvcRequestBuilders.get("/api/v1/managements/" + managementId + "/complete-case"))
                .andReturn().getResponse().getContentAsString());
        int procedureId = firstProcedureOf(managementId);

        DocumentType documentType = documentTypeRepository.findAll().stream().findFirst().orElseGet(() -> {
            DocumentType created = new DocumentType();
            created.setName("Money doc " + System.nanoTime());
            created.setExpires(false);
            created.setDeliveredBy(BusinessConstants.DocumentationExternalEntity);
            created.setReturned(false);
            created.setEnabled(true);
            return documentTypeRepository.save(created);
        });
        MvcResult documentResult = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/submitted-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"typeId": %d, "procedureId": %d, "date": "2026-01-10", "name": "Cost",
                                 "deliveredBy": "%s"}
                                """.formatted(documentType.getIdDocumentType(), procedureId,
                                BusinessConstants.DocumentationExternalEntity)))
                .andReturn();
        assertThat(documentResult.getResponse().getStatus()).isEqualTo(201);
        int documentId = BudgetMoneyHttp.MAPPER.readTree(documentResult.getResponse().getContentAsString())
                .path("idSubmittedDocument").asInt(BudgetMoneyHttp.MAPPER
                        .readTree(documentResult.getResponse().getContentAsString()).path("id").asInt());

        MvcResult cost = mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/managements/" + managementId + "/external-entity-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountToPay\": 400}"))
                .andReturn();
        assertThat(cost.getResponse().getStatus()).isEqualTo(200);
        assertThat(submittedDocumentRepository.findById(documentId).orElseThrow().getFlagged()).isFalse();

        BigDecimal total = BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue();
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, total.toPlainString());

        assertRefusedUnchanged(budgetId, total.toPlainString(), mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/managements/" + managementId + "/external-entity-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountToPay\": 10}"))
                .andReturn());
        mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/managements/" + managementId + "/external-entity-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountToPay\": 400}"))
                .andReturn();
        assertRefusedUnchanged(budgetId, total.toPlainString(), mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/managements/" + managementId + "/external-entity-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountToPay\": null}"))
                .andReturn());
        mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/managements/" + managementId + "/external-entity-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountToPay\": 400}"))
                .andReturn();

        int otherBudget = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("10"), "PENDIENTE");
        int otherManagementNotary = notary;
        MvcResult otherManagement = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/managements/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"number": %d, "heading": "Other money case", "budgetId": %d,
                                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                                """.formatted((int) (System.nanoTime() % 100000), otherBudget, otherManagementNotary,
                                statusId, typeId)))
                .andReturn();
        int otherProcedureId = firstProcedureOf(BudgetMoneyHttp.MAPPER
                .readTree(otherManagement.getResponse().getContentAsString()).get("idManagement").asInt());

        assertRefusedUnchanged(budgetId, total.toPlainString(), mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/submitted-documents/" + documentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"procedureId\": %d}".formatted(otherProcedureId)))
                .andReturn());
        assertRefusedUnchanged(budgetId, total.toPlainString(),
                mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/submitted-documents/" + documentId))
                        .andReturn());
        assertRefusedUnchanged(budgetId, total.toPlainString(), mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/procedures/" + procedureId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idProcedureType": %d, "idManagement": %d, "idBudget": %d}
                                """.formatted(typeId, managementId, otherBudget)))
                .andReturn());
        assertRefusedUnchanged(budgetId, total.toPlainString(),
                mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/procedures/" + procedureId)).andReturn());

        assertRefusedUnchanged(budgetId, total.toPlainString(), mockMvc.perform(MockMvcRequestBuilders.put(
                        "/api/v1/managements/" + managementId + "/complete-case")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"number": %d, "heading": "Money case", "budgetId": %d,
                                 "notaryId": %d, "statusManagementId": %d, "typeProcedureId": %d}
                                """.formatted(complete.get("number").asInt(), otherBudget, notary,
                                complete.get("statusManagementId").asInt(), typeId)))
                .andReturn());
    }

    private int firstProcedureOf(int managementId) throws Exception {
        MvcResult procedures = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/procedures")
                        .param("size", "200"))
                .andReturn();
        var root = BudgetMoneyHttp.MAPPER.readTree(procedures.getResponse().getContentAsString());
        var content = root.has("content") ? root.get("content") : root;
        for (var node : content) {
            if (node.path("fkIdManagement").path("idManagement").asInt() == managementId) {
                return node.path("idProcedure").asInt();
            }
        }
        throw new IllegalStateException("no procedure for management " + managementId + ": " + root);
    }

    private int managementStatus() {
        ManagementStatus status = new ManagementStatus();
        status.setName("Money status " + System.nanoTime());
        return managementStatusRepository.save(status).getIdManagementStatus();
    }

    private int procedureType() {
        ProcedureType type = new ProcedureType();
        type.setName("Money proc " + System.nanoTime());
        type.setEnabled(true);
        type.setIsArchived(false);
        type.setIsRegistered(false);
        type.setAssociatesProperties(false);
        return procedureTypeRepository.save(type).getIdProcedureType();
    }

    private void assertRefusedUnchanged(int budgetId, String total, MvcResult result) throws Exception {
        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue())
                .isEqualByComparingTo(total);
    }
}
