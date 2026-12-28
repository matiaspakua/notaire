package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Each refusal writes one log line with the budget id and the rule, and no
 * amount or name. Issue #2616, scenario 20.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Budget refusal log on PostgreSQL (#2616)")
class BudgetRefusalLogPgIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;
    private ListAppender<ILoggingEvent> appender;
    private Logger root;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        appender = new ListAppender<>();
        appender.start();
        root.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        root.detachAppender(appender);
    }

    @Test
    @DisplayName("refusedPaymentLogsTheBudgetIdAndTheRuleWithoutAmountsOrTheClientName")
    void refusedPaymentLogsTheBudgetIdAndTheRuleWithoutAmountsOrTheClientName() throws Exception {
        String marker = "SecretName" + System.nanoTime();
        int personId = BudgetMoneyHttp.createPerson(mockMvc, "26lg" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, personId, new BigDecimal("100"), "PENDIENTE");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "100");
        appender.list.clear();

        BudgetMoneyHttp.postPayment(mockMvc, budgetId, "50");

        assertOneRefusal(budgetId, "PAYMENT_ABOVE_BALANCE", marker, "50.00", "$50");
    }

    @Test
    @DisplayName("refusedAgreedItemChangeLogsTheBudgetIdAndTheRule")
    void refusedAgreedItemChangeLogsTheBudgetIdAndTheRule() throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26la" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "100", 0, "NORMAL");
        BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, "APROBADO", "100");
        appender.list.clear();

        BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "80", 0, "NORMAL", "n", "r");

        assertOneRefusal(budgetId, "AGREED_BUDGET_FIXED", "Fee", "80.00");
    }

    @Test
    @DisplayName("refusedTotalBelowPaidLogsTheBudgetIdAndTheRule")
    void refusedTotalBelowPaidLogsTheBudgetIdAndTheRule() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, BigDecimal.ZERO, "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "1000", 0, "NORMAL");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "800");
        appender.list.clear();

        BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "700", 0, "NORMAL", "n", "r");

        assertOneRefusal(budgetId, "TOTAL_BELOW_PAID", "Fee", "700.00", "800.00");
    }

    @Test
    @DisplayName("refusedBudgetDeletionLogsTheBudgetIdAndTheRule")
    void refusedBudgetDeletionLogsTheBudgetIdAndTheRule() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "40");
        appender.list.clear();

        BudgetMoneyHttp.deleteBudget(mockMvc, budgetId);

        assertOneRefusal(budgetId, "BUDGET_HAS_PAYMENTS", "Budget money rules", "40.00");
    }

    private void assertOneRefusal(int budgetId, String rule, String... forbidden) {
        List<String> lines = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        List<String> refusal = lines.stream().filter(line -> line.contains(rule)).toList();
        assertThat(refusal).as("one log line for %s", rule).hasSize(1);
        assertThat(refusal.get(0)).contains(String.valueOf(budgetId)).contains(rule);
        String joined = String.join("\n", lines);
        for (String value : forbidden) {
            assertThat(joined).doesNotContain(value);
        }
        assertThat(joined).doesNotContain("Payment IT");
    }
}
