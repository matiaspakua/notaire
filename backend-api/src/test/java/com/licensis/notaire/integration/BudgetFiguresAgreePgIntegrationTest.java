package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.application.usecase.report.ReportLocaleFormats;
import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Summary, case summary and PDF show the same total and balance, and
 * total = paid + balance. Issue #2616, scenario 18.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Budget figures agree on PostgreSQL (#2616)")
class BudgetFiguresAgreePgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private ProcedureTypeRepository procedureTypeRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("noItemsUsesThePropertyAmountAndTotalEqualsPaidPlusBalance")
    void noItemsUsesThePropertyAmountAndTotalEqualsPaidPlusBalance() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("250"), "PENDIENTE");
        assertFiguresAgree(budgetId, "250");
    }

    @Test
    @DisplayName("discountPercentageAndPartialPaymentAgreeAcrossSummaryCaseAndPdf")
    void discountPercentageAndPartialPaymentAgreeAcrossSummaryCaseAndPdf() throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26fg" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, BigDecimal.ZERO, "PENDIENTE");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "1000", 0, "NORMAL");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Off", "100", 0, "DESCUENTO");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Tax", "0", 10, "RECARGO");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "200");
        assertFiguresAgree(budgetId, null);
    }

    @Test
    @DisplayName("orderDependentItemsStillShow1210OnEveryReading")
    void orderDependentItemsStillShow1210OnEveryReading() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, BigDecimal.ZERO, "PENDIENTE");
        int first = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Base", "1000", 0, "NORMAL");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Extra", "100", 0, "NORMAL");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Percent", "0", 10, "RECARGO");
        BudgetMoneyHttp.putItem(mockMvc, first, budgetId, "Base", "1000", 0, "NORMAL", "rewritten", "r");
        assertFiguresAgree(budgetId, "1210");
    }

    @Test
    @DisplayName("overpaidBudgetKeepsTotalEqualToPaidPlusBalance")
    void overpaidBudgetKeepsTotalEqualToPaidPlusBalance() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "100");
        BudgetMoneyHttp.overwritePaymentAmount(jdbc, paymentId, "150");
        assertFiguresAgree(budgetId, "100");
    }

    private void assertFiguresAgree(int budgetId, String expectedTotal) throws Exception {
        var summary = BudgetMoneyHttp.summary(mockMvc, budgetId);
        BigDecimal total = summary.get("total").decimalValue();
        BigDecimal balance = summary.get("pendingBalance").decimalValue();
        BigDecimal paid = BigDecimal.ZERO;
        if (summary.has("payments") && summary.get("payments").isArray()) {
            for (var payment : summary.get("payments")) {
                paid = paid.add(payment.get("amount").decimalValue());
            }
        }
        if (expectedTotal != null) {
            assertThat(total).isEqualByComparingTo(expectedTotal);
        }
        assertThat(total).isEqualByComparingTo(paid.add(balance));

        int managementId = linkCase(budgetId);
        MvcResult financial = mockMvc.perform(
                MockMvcRequestBuilders.get("/api/v1/managements/" + managementId + "/financial-summary"))
                .andReturn();
        assertThat(financial.getResponse().getStatus()).isEqualTo(200);
        var caseSummary = BudgetMoneyHttp.MAPPER.readTree(financial.getResponse().getContentAsString());
        assertThat(caseSummary.get("totalBudgeted").decimalValue()).isEqualByComparingTo(total);
        assertThat(caseSummary.get("pendingBalance").decimalValue()).isEqualByComparingTo(balance);

        MvcResult pdf = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/reports/budget/" + budgetId))
                .andReturn();
        assertThat(pdf.getResponse().getStatus()).isEqualTo(200);
        try (PDDocument document = Loader.loadPDF(pdf.getResponse().getContentAsByteArray())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains(ReportLocaleFormats.money(total));
            assertThat(text).contains(ReportLocaleFormats.money(balance));
        }
    }

    private int linkCase(int budgetId) throws Exception {
        int notary = BudgetMoneyHttp.createPerson(mockMvc, "26cs" + (System.nanoTime() % 100000));
        MvcResult management = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/managements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"heading": "Figures", "dateStart": "2026-01-01", "number": %d,
                                 "notaryPersonId": %d}
                                """.formatted((int) (System.nanoTime() % 100000), notary)))
                .andReturn();
        int managementId = BudgetMoneyHttp.MAPPER.readTree(management.getResponse().getContentAsString())
                .get("idManagement").asInt();
        ProcedureType type = new ProcedureType();
        type.setName("Figures " + System.nanoTime());
        type.setEnabled(true);
        type.setIsArchived(false);
        type.setIsRegistered(false);
        type.setAssociatesProperties(false);
        type = procedureTypeRepository.save(type);
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/procedures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idProcedureType": %d, "idManagement": %d, "idBudget": %d}
                                """.formatted(type.getIdProcedureType(), managementId, budgetId)))
                .andReturn();
        return managementId;
    }
}
