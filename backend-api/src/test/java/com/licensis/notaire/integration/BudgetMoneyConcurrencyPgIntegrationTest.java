package com.licensis.notaire.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.licensis.notaire.testing.BudgetMoneyHttp;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Concurrent money writes on one budget, PostgreSQL only. H2 proves nothing about
 * the lock. Issue #2616, scenarios 4, 5, 10, 13 and 16.
 */
@SpringBootTest
@ActiveProfiles("integration")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Tag("pg-integration")
@DisplayName("Budget money writes at once on PostgreSQL (#2616)")
class BudgetMoneyConcurrencyPgIntegrationTest extends BaseIntegrationTest {

    @DynamicPropertySource
    static void poolForConcurrentWrites(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "16");
    }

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
    @DisplayName("eightPaymentsOf100AtOnceAcceptOneAndLeaveTheBalanceAtZero")
    void eightPaymentsOf100AtOnceAcceptOneAndLeaveTheBalanceAtZero() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        List<Integer> statuses = runTogether(8, () -> BudgetMoneyHttp.postPayment(mockMvc, budgetId, "100")
                .getResponse().getStatus());

        long accepted = statuses.stream().filter(status -> status == 201).count();
        long refused = statuses.stream().filter(status -> status == 409).count();
        assertThat(accepted).isEqualTo(1);
        assertThat(refused).isEqualTo(7);
        assertThat(BudgetMoneyHttp.paidSum(jdbc, budgetId)).isEqualByComparingTo("100");
        assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("pendingBalance").decimalValue())
                .isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("editsAndNewPaymentsAtOnceNeverRaiseThePaidSumAboveTheTotal")
    void editsAndNewPaymentsAtOnceNeverRaiseThePaidSumAboveTheTotal() throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");
        int first = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "20");
        int second = BudgetMoneyHttp.createPayment(mockMvc, budgetId, "20");

        for (int round = 0; round < 5; round++) {
            runTogether(4, index -> {
                if (index % 2 == 0) {
                    return BudgetMoneyHttp.postPayment(mockMvc, budgetId, "30").getResponse().getStatus();
                }
                int paymentId = index == 1 ? first : second;
                return BudgetMoneyHttp.putPayment(mockMvc, paymentId, "40").getResponse().getStatus();
            });
            assertThat(BudgetMoneyHttp.paidSum(jdbc, budgetId)).isLessThanOrEqualTo(new BigDecimal("100"));
        }
    }

    @Test
    @DisplayName("approvingWhileAnItemChangesPutsTheChangeInTheTotalOrRefusesIt")
    void approvingWhileAnItemChangesPutsTheChangeInTheTotalOrRefusesIt() throws Exception {
        assertApproveAndReprice(true);
        assertApproveAndReprice(false);
    }

    @Test
    @DisplayName("aPaymentAndAPriceReductionAtOnceNeverLeavePaidAboveTheResultingTotal")
    void aPaymentAndAPriceReductionAtOnceNeverLeavePaidAboveTheResultingTotal() throws Exception {
        assertPaymentAndReduction(true);
        assertPaymentAndReduction(false);
    }

    @Test
    @DisplayName("aPaymentAndTheDeletionOfItsBudgetAtOnceKeepAnAcceptedPaymentWithItsBudget")
    void aPaymentAndTheDeletionOfItsBudgetAtOnceKeepAnAcceptedPaymentWithItsBudget() throws Exception {
        assertPaymentAndDelete(true);
        assertPaymentAndDelete(false);
    }

    @Test
    @DisplayName("movingItemsBetweenTwoBudgetsInBothDirectionsAtOnceDoesNotDeadlock")
    void movingItemsBetweenTwoBudgetsInBothDirectionsAtOnceDoesNotDeadlock() throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26mv" + (System.nanoTime() % 100000));
        int left = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("1000"), "PENDIENTE");
        int right = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("1000"), "PENDIENTE");
        int leftItem = BudgetMoneyHttp.createItem(mockMvc, left, "Left", "100", 0, "NORMAL");
        int rightItem = BudgetMoneyHttp.createItem(mockMvc, right, "Right", "100", 0, "NORMAL");

        List<Integer> statuses = runTogether(2, index -> {
            if (index == 0) {
                return BudgetMoneyHttp.putItem(mockMvc, leftItem, right, "Left", "100", 0, "NORMAL", "n", "r")
                        .getResponse().getStatus();
            }
            return BudgetMoneyHttp.putItem(mockMvc, rightItem, left, "Right", "100", 0, "NORMAL", "n", "r")
                    .getResponse().getStatus();
        });
        assertThat(statuses).allMatch(status -> status == 200 || status == 409);
    }

    private void assertApproveAndReprice(boolean approveFirst) throws Exception {
        int client = BudgetMoneyHttp.createPerson(mockMvc, "26ap" + (System.nanoTime() % 100000));
        int budgetId = BudgetMoneyHttp.createBudget(mockMvc, client, new BigDecimal("100"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "100", 0, "NORMAL");

        runTogether(2, index -> {
            boolean approve = approveFirst ? index == 0 : index == 1;
            if (approve) {
                return BudgetMoneyHttp.putBudget(mockMvc, budgetId, client, "APROBADO", "100")
                        .getResponse().getStatus();
            }
            return BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "150", 0, "NORMAL", "n", "r")
                    .getResponse().getStatus();
        });

        String status = BudgetMoneyHttp.budget(mockMvc, budgetId).get("status").asText();
        BigDecimal total = BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue();
        MvcResult item = mockMvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/items/" + itemId))
                .andReturn();
        BigDecimal value = BudgetMoneyHttp.MAPPER.readTree(item.getResponse().getContentAsString())
                .get("value").decimalValue();
        if ("APROBADO".equals(status) && value.compareTo(new BigDecimal("150")) == 0) {
            assertThat(total).isEqualByComparingTo("150");
        } else if ("APROBADO".equals(status)) {
            assertThat(value).isEqualByComparingTo("100");
            assertThat(total).isEqualByComparingTo("100");
        }
        if ("APROBADO".equals(status)) {
            assertThat(BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "180", 0, "NORMAL", "n", "r")
                    .getResponse().getStatus()).isEqualTo(409);
            assertThat(BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue())
                    .isEqualByComparingTo(total);
        }
    }

    private void assertPaymentAndReduction(boolean paymentFirst) throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("1000"), "PENDIENTE");
        int itemId = BudgetMoneyHttp.createItem(mockMvc, budgetId, "Fee", "1000", 0, "NORMAL");
        BudgetMoneyHttp.createPayment(mockMvc, budgetId, "800");

        runTogether(2, index -> {
            boolean pay = paymentFirst ? index == 0 : index == 1;
            if (pay) {
                return BudgetMoneyHttp.postPayment(mockMvc, budgetId, "200").getResponse().getStatus();
            }
            return BudgetMoneyHttp.putItem(mockMvc, itemId, budgetId, "Fee", "700", 0, "NORMAL", "n", "r")
                    .getResponse().getStatus();
        });

        BigDecimal paid = BudgetMoneyHttp.paidSum(jdbc, budgetId);
        BigDecimal total = BudgetMoneyHttp.summary(mockMvc, budgetId).get("total").decimalValue();
        assertThat(paid).isLessThanOrEqualTo(total);
    }

    private void assertPaymentAndDelete(boolean paymentFirst) throws Exception {
        int budgetId = BudgetMoneyHttp.createIsolatedBudget(mockMvc, new BigDecimal("100"), "PENDIENTE");

        List<Integer> statuses = runTogether(2, index -> {
            boolean pay = paymentFirst ? index == 0 : index == 1;
            if (pay) {
                return BudgetMoneyHttp.postPayment(mockMvc, budgetId, "40").getResponse().getStatus();
            }
            return BudgetMoneyHttp.deleteBudget(mockMvc, budgetId).getResponse().getStatus();
        });

        boolean paymentAccepted = statuses.contains(201);
        if (paymentAccepted) {
            assertThat(BudgetMoneyHttp.budgetExists(jdbc, budgetId)).isTrue();
            assertThat(BudgetMoneyHttp.paymentCount(jdbc, budgetId)).isEqualTo(1);
        }
    }

    private List<Integer> runTogether(int n, IndexedCall call) throws Exception {
        CyclicBarrier start = new CyclicBarrier(n);
        try (ExecutorService pool = Executors.newFixedThreadPool(n)) {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int index = i;
                tasks.add(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return call.run(index);
                });
            }
            List<Future<Integer>> futures = pool.invokeAll(tasks);
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        }
    }

    private List<Integer> runTogether(int n, Callable<Integer> call) throws Exception {
        return runTogether(n, index -> call.call());
    }

    @FunctionalInterface
    private interface IndexedCall {
        int run(int index) throws Exception;
    }
}
