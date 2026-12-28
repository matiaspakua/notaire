package com.licensis.notaire.testing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * HTTP fixtures for the budget money-rule tests of issue #2616.
 */
public final class BudgetMoneyHttp {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private BudgetMoneyHttp() {
    }

    public static Integer createPerson(MockMvc mockMvc, String identificationNumber) throws Exception {
        return BudgetPaymentTestFixtures.createPerson(mockMvc, identificationNumber);
    }

    public static Integer createBudget(MockMvc mockMvc, Integer clientId, BigDecimal propertyAmount, String status)
            throws Exception {
        String body = """
                {"number": %d, "date": "2026-01-01", "heading": "Budget money rules",
                 "status": "%s", "propertyAmount": %s, "person": {"personId": %d}}
                """.formatted((int) (System.nanoTime() % 100000), status, propertyAmount.toPlainString(), clientId);
        MvcResult result = mockMvc.perform(post("/api/v1/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString()).get("idBudget").asInt();
    }

    public static Integer createIsolatedBudget(MockMvc mockMvc, BigDecimal propertyAmount, String status)
            throws Exception {
        Integer clientId = createPerson(mockMvc, "26" + (System.nanoTime() % 1_000_000));
        return createBudget(mockMvc, clientId, propertyAmount, status);
    }

    public static Integer createItem(MockMvc mockMvc, int budgetId, String name, String value, Integer percentage,
            String type) throws Exception {
        String percentageJson = percentage == null ? "null" : percentage.toString();
        String body = """
                {"name": "%s", "value": %s, "percentage": %s, "type": "%s", "budgetId": %d, "notes": "n", "reason": "r"}
                """.formatted(name, value, percentageJson, type, budgetId);
        MvcResult result = mockMvc.perform(post("/api/v1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString()).get("idItem").asInt();
    }

    public static MvcResult postPayment(MockMvc mockMvc, int budgetId, String amount) throws Exception {
        String body = """
                {"idBudget": %d, "amount": %s, "date": "2026-01-15", "notes": "pay"}
                """.formatted(budgetId, amount);
        return mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static int createPayment(MockMvc mockMvc, int budgetId, String amount) throws Exception {
        MvcResult result = postPayment(mockMvc, budgetId, amount);
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException("payment create failed: " + result.getResponse().getStatus()
                    + " " + result.getResponse().getContentAsString());
        }
        return MAPPER.readTree(result.getResponse().getContentAsString()).get("idPayment").asInt();
    }

    public static MvcResult putPayment(MockMvc mockMvc, int paymentId, String amount) throws Exception {
        String body = """
                {"amount": %s, "date": "2026-01-15", "notes": "edit"}
                """.formatted(amount);
        return mockMvc.perform(put("/api/v1/payments/" + paymentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static JsonNode payment(MockMvc mockMvc, int paymentId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/payments/" + paymentId))
                .andExpect(status().isOk())
                .andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString());
    }

    public static JsonNode summary(MockMvc mockMvc, int budgetId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/budgets/" + budgetId + "/summary"))
                .andExpect(status().isOk())
                .andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString());
    }

    public static JsonNode budget(MockMvc mockMvc, int budgetId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/budgets/" + budgetId))
                .andExpect(status().isOk())
                .andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString());
    }

    public static MvcResult putBudget(MockMvc mockMvc, int budgetId, Integer personId, String status,
            String propertyAmount) throws Exception {
        String statusJson = status == null ? "null" : "\"" + status + "\"";
        String body = """
                {"number": 1, "date": "2026-01-01", "heading": "Budget money rules",
                 "status": %s, "propertyAmount": %s, "person": {"personId": %d}}
                """.formatted(statusJson, propertyAmount, personId);
        return mockMvc.perform(put("/api/v1/budgets/" + budgetId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static MvcResult putItem(MockMvc mockMvc, int itemId, int budgetId, String name, String value,
            Integer percentage, String type, String notes, String reason) throws Exception {
        String percentageJson = percentage == null ? "null" : percentage.toString();
        String body = """
                {"name": "%s", "value": %s, "percentage": %s, "type": "%s", "budgetId": %d,
                 "notes": "%s", "reason": "%s"}
                """.formatted(name, value, percentageJson, type, budgetId, notes, reason);
        return mockMvc.perform(put("/api/v1/items/" + itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    public static MvcResult deleteItem(MockMvc mockMvc, int itemId) throws Exception {
        return mockMvc.perform(delete("/api/v1/items/" + itemId)).andReturn();
    }

    public static MvcResult deleteBudget(MockMvc mockMvc, int budgetId) throws Exception {
        return mockMvc.perform(delete("/api/v1/budgets/" + budgetId)).andReturn();
    }

    public static BigDecimal paidSum(JdbcTemplate jdbc, int budgetId) {
        BigDecimal sum = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE fk_id_budget = ?",
                BigDecimal.class, budgetId);
        return sum == null ? BigDecimal.ZERO : sum;
    }

    public static void overwritePaymentAmount(JdbcTemplate jdbc, int paymentId, String amount) {
        jdbc.update("UPDATE payments SET amount = ? WHERE id = ?", new BigDecimal(amount), paymentId);
    }

    public static int paymentCount(JdbcTemplate jdbc, int budgetId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM payments WHERE fk_id_budget = ?", Integer.class, budgetId);
        return count == null ? 0 : count;
    }

    public static boolean budgetExists(JdbcTemplate jdbc, int budgetId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM budgets WHERE id = ?", Integer.class, budgetId);
        return count != null && count > 0;
    }

    public static boolean paymentExists(JdbcTemplate jdbc, int paymentId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM payments WHERE id = ?", Integer.class, paymentId);
        return count != null && count > 0;
    }
}
