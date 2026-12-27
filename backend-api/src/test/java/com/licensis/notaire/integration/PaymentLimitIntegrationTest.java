package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Payment limit over HTTP on H2 so {@code mvn test} sees the refusals. The same
 * cases run on PostgreSQL in {@link PaymentLimitPgIntegrationTest}. Issue #2616.
 */
@SpringBootTest
@ActiveProfiles("test-h2")
@DisplayName("Payment limit over HTTP (#2616)")
class PaymentLimitIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("editingPaymentOf100To999IsRefusedAndLeavesThePaymentAt100")
    void editingPaymentOf100To999IsRefusedAndLeavesThePaymentAt100() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "100");

        MvcResult edit = BudgetMoneyHttp.putPayment(mockMvc, paymentId, "999");

        assertThat(edit.getResponse().getStatus()).isEqualTo(409);
        assertThat(BudgetMoneyHttp.payment(mockMvc, paymentId).get("amount").decimalValue())
                .isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("editing30To60OnABudgetPaid40And30SettlesTheBalance")
    void editing30To60OnABudgetPaid40And30SettlesTheBalance() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "40");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "30");

        MvcResult edit = BudgetMoneyHttp.putPayment(mockMvc, paymentId, "60");

        assertThat(edit.getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("pendingBalance").decimalValue())
                .isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("overpaidBudgetAcceptsALowerOrEqualPaymentAndRefusesARaise")
    void overpaidBudgetAcceptsALowerOrEqualPaymentAndRefusesARaise() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "100");
        BudgetMoneyHttp.overwritePaymentAmount(jdbc, paymentId, "150");

        assertThat(BudgetMoneyHttp.putPayment(mockMvc, paymentId, "150").getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.putPayment(mockMvc, paymentId, "120").getResponse().getStatus()).isEqualTo(200);
        assertThat(BudgetMoneyHttp.payment(mockMvc, paymentId).get("amount").decimalValue())
                .isEqualByComparingTo("120");

        MvcResult raise = BudgetMoneyHttp.putPayment(mockMvc, paymentId, "130");
        assertThat(raise.getResponse().getStatus()).isEqualTo(409);
        assertThat(BudgetMoneyHttp.payment(mockMvc, paymentId).get("amount").decimalValue())
                .isEqualByComparingTo("120");
    }

    @Test
    @DisplayName("paymentAboveTheBalanceAnswersTheStandardErrorBodyOnCreateAndEdit")
    void paymentAboveTheBalanceAnswersTheStandardErrorBodyOnCreateAndEdit() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "40");

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/payments")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"idBudget": %d, "amount": 999, "date": "2026-01-15"}
                                """.formatted(budgetId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.details.rule").value("PAYMENT_ABOVE_BALANCE"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/v1/payments/" + paymentId)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 999}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.details.rule").value("PAYMENT_ABOVE_BALANCE"));
        assertThat(BudgetMoneyHttp.payment(mockMvc, paymentId).get("amount").decimalValue())
                .isEqualByComparingTo("40");
    }
}
