package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Scenario 17: items 1000, 100 and 10% total 1210 in creation order. Updating the
 * first item before the read makes PostgreSQL return it last when the query has
 * no order, and the compounded total becomes 1110. Issue #2616.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Budget total does not depend on read order (#2616)")
class BudgetTotalOrderPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("itemsCreatedAs1000Then100Then10PercentTotal1210AfterTheFirstItemIsUpdated")
    void itemsCreatedAs1000Then100Then10PercentTotal1210AfterTheFirstItemIsUpdated() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, BigDecimal.ZERO, "PENDIENTE");
        int first = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Base", "1000", 0, "NORMAL");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Extra", "100", 0, "NORMAL");
        BudgetMoneyHttp.createItem(mockMvc, budgetId, "Percent", "0", 10, "RECARGO");

        BudgetMoneyHttp.putItem(mockMvc, first, budgetId, "Base", "1000", 0, "NORMAL", "rewritten", "r");

        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue())
                .isEqualByComparingTo("1210");
    }
}
