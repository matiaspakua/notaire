package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Budget deletion on PostgreSQL (#2616)")
class BudgetDeletionPgIntegrationTest extends BaseIntegrationTest {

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
    @DisplayName("deletingABudgetWithAPaymentAnswers409AndKeepsBoth")
    void deletingABudgetWithAPaymentAnswers409AndKeepsBoth() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "40");

        MvcResult deleted = BudgetMoneyHttp.deleteBudget(mockMvc, budgetId);

        assertThat(deleted.getResponse().getStatus()).isEqualTo(409);
        assertThat(BudgetMoneyHttp.budgetExists(jdbc, budgetId)).isTrue();
        assertThat(BudgetMoneyHttp.paymentExists(jdbc, paymentId)).isTrue();
    }

    @Test
    @DisplayName("deletingABudgetWithoutPaymentsAnswers204")
    void deletingABudgetWithoutPaymentsAnswers204() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        mockMvc.perform(delete("/api/v1/budgets/" + budgetId)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("deletingAPersonWhoseBudgetHasAPaymentAnswers409AndKeepsThePayment")
    void deletingAPersonWhoseBudgetHasAPaymentAnswers409AndKeepsThePayment() throws Exception {
        int personId = BudgetMoneyHttp.createPerson(mockMvc, "26pg" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, personId, new BigDecimal("100"), "PENDIENTE");
        int paymentId = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "40");

        MvcResult deleted = mockMvc.perform(delete("/api/v1/people/" + personId)).andReturn();

        assertThat(deleted.getResponse().getStatus()).isEqualTo(409);
        assertThat(BudgetMoneyHttp.paymentExists(jdbc, paymentId)).isTrue();
    }
}
