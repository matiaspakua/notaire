package com.licensis.notaire.adapter.in.web.payment;


import com.licensis.notaire.application.port.in.payment.DeletePaymentUseCase;
import com.licensis.notaire.application.port.in.payment.EditPaymentCommand;
import com.licensis.notaire.application.port.in.payment.EditPaymentUseCase;
import com.licensis.notaire.application.port.in.payment.GetPaymentStatusUseCase;
import com.licensis.notaire.application.port.in.payment.ProcessPaymentCommand;
import com.licensis.notaire.application.port.in.payment.ProcessPaymentUseCase;
import com.licensis.notaire.application.port.in.payment.QueryPaymentsUseCase;
import com.licensis.notaire.domain.payment.PaymentDetails;
import com.licensis.notaire.domain.payment.PaymentStatus;
import com.licensis.notaire.domain.payment.BudgetRule;
import com.licensis.notaire.exception.BudgetRuleViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Characterization tests for the payment inbound web adapter: same URLs, same status
 * codes and same JSON as before the hexagonal refactor (ADR-021), now driven through the
 * inbound ports instead of the legacy {@code PaymentService}.
 */
@DisplayName("PaymentController unit tests")
@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private ProcessPaymentUseCase processPaymentUseCase;

    @Mock
    private EditPaymentUseCase editPaymentUseCase;

    @Mock
    private DeletePaymentUseCase deletePaymentUseCase;

    @Mock
    private QueryPaymentsUseCase queryPaymentsUseCase;

    @Mock
    private GetPaymentStatusUseCase paymentStatusUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        PaymentController controller = new PaymentController(processPaymentUseCase, editPaymentUseCase,
                deletePaymentUseCase, queryPaymentsUseCase, paymentStatusUseCase);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new com.licensis.notaire.config.GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    private PaymentDetails buildPayment() {
        return new PaymentDetails(1, 10, new java.math.BigDecimal("500.0"), LocalDate.now(), null, "Test payment");
    }

    private LocalDate toDate(LocalDate localDate) {
        return localDate;
    }

    @Test
    @DisplayName("GET /api/v1/payments returns one page sorted by id")
    void shouldGetAllPayments() throws Exception {
        when(queryPaymentsUseCase.findPage(0, 20, "idPayment,desc"))
                .thenReturn(new QueryPaymentsUseCase.PageResult(List.of(buildPayment()), 0, 20, 1));
        mockMvc.perform(get("/api/v1/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].idPayment").value(1))
                .andExpect(jsonPath("$.content[0].amount").value(500.0))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /api/v1/payments should return 500 ErrorResponse via GlobalExceptionHandler (#579)")
    void shouldReturnServerErrorWhenGetAllFails() throws Exception {
        when(queryPaymentsUseCase.findPage(0, 20, "idPayment,desc")).thenThrow(new RuntimeException("Database error"));
        mockMvc.perform(get("/api/v1/payments"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    @DisplayName("GET /api/v1/payments/{id} should return 200 when the payment is found")
    void shouldGetPaymentById() throws Exception {
        when(queryPaymentsUseCase.findById(1)).thenReturn(Optional.of(buildPayment()));
        mockMvc.perform(get("/api/v1/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPayment").value(1));
    }

    @Test
    @DisplayName("GET /api/v1/payments/{id} should return 404 when the payment is not found")
    void shouldReturn404WhenPaymentNotFound() throws Exception {
        when(queryPaymentsUseCase.findById(999)).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/payments/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/v1/payments/{id} should include the associated budget")
    void shouldIncludeBudgetWhenRetrievingPaymentById() throws Exception {
        when(queryPaymentsUseCase.findById(1)).thenReturn(Optional.of(buildPayment()));
        mockMvc.perform(get("/api/v1/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idBudget").value(10));
    }

    @Test
    @DisplayName("GET /api/v1/payments/{id} should return 500 on service error")
    void shouldReturnServerErrorOnGetById() throws Exception {
        when(queryPaymentsUseCase.findById(anyInt())).thenThrow(new RuntimeException("Service error"));
        mockMvc.perform(get("/api/v1/payments/1"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id} should return payments for the budget")
    void shouldGetPaymentsByBudget() throws Exception {
        when(queryPaymentsUseCase.findByBudget(10)).thenReturn(List.of(buildPayment()));
        mockMvc.perform(get("/api/v1/payments/budget/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(500.0));
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id} should include the budget on each entry")
    void shouldIncludeBudgetOnEachListedPayment() throws Exception {
        when(queryPaymentsUseCase.findByBudget(10)).thenReturn(List.of(buildPayment()));
        mockMvc.perform(get("/api/v1/payments/budget/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idBudget").value(10));
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id} should return 500 on error")
    void shouldReturnServerErrorOnBudgetQuery() throws Exception {
        when(queryPaymentsUseCase.findByBudget(anyInt())).thenThrow(new RuntimeException("DB error"));
        mockMvc.perform(get("/api/v1/payments/budget/10"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id}/balance should return the pending balance")
    void shouldGetPendingBalance() throws Exception {
        when(paymentStatusUseCase.pendingBalance(10)).thenReturn(new java.math.BigDecimal("1000.0"));
        mockMvc.perform(get("/api/v1/payments/budget/10/balance"))
                .andExpect(status().isOk())
                .andExpect(content().string("1000.0"));
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id}/balance should return 404 for an invalid budget")
    void shouldReturn404ForInvalidBudget() throws Exception {
        when(paymentStatusUseCase.pendingBalance(999)).thenThrow(new IllegalArgumentException("Not found"));
        mockMvc.perform(get("/api/v1/payments/budget/999/balance"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id}/balance should return 500 on error")
    void shouldReturnServerErrorOnBalanceCalculation() throws Exception {
        when(paymentStatusUseCase.pendingBalance(anyInt())).thenThrow(new RuntimeException("Calculation error"));
        mockMvc.perform(get("/api/v1/payments/budget/10/balance"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id}/status should return the payment status")
    void shouldGetStatusPayment() throws Exception {
        when(paymentStatusUseCase.status(10)).thenReturn(PaymentStatus.PARTIAL);
        mockMvc.perform(get("/api/v1/payments/budget/10/status"))
                .andExpect(status().isOk())
                .andExpect(content().string("\"PARTIAL\""));
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id}/status should return 404 for an invalid budget")
    void shouldReturn404ForStatusOfInvalidBudget() throws Exception {
        when(paymentStatusUseCase.status(999)).thenThrow(new IllegalArgumentException("Not found"));
        mockMvc.perform(get("/api/v1/payments/budget/999/status"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/v1/payments/budget/{id}/status should return 500 on error")
    void shouldReturnServerErrorOnStatusCalculation() throws Exception {
        when(paymentStatusUseCase.status(anyInt())).thenThrow(new RuntimeException("Calculation error"));
        mockMvc.perform(get("/api/v1/payments/budget/10/status"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/v1/payments/date should return payments in a date range")
    void shouldGetPaymentsByDateRange() throws Exception {
        when(queryPaymentsUseCase.findByDateRange(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(buildPayment()));

        mockMvc.perform(get("/api/v1/payments/date")
                .param("startDate", "2026-01-01")
                .param("endDate", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(500.0));

        verify(queryPaymentsUseCase).findByDateRange(
                toDate(LocalDate.of(2026, 1, 1)), toDate(LocalDate.of(2026, 12, 31)));
    }

    @Test
    @DisplayName("GET /api/v1/payments/date answers 400 when startDate is after endDate (#1557)")
    void shouldRejectInvertedDateRange() throws Exception {
        mockMvc.perform(get("/api/v1/payments/date")
                .param("startDate", "2026-12-31")
                .param("endDate", "2026-01-01"))
                .andExpect(status().isBadRequest());
        verify(queryPaymentsUseCase, never()).findByDateRange(any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    @DisplayName("GET /api/v1/payments/date answers 400 for a malformed or missing date (#1557)")
    void shouldRejectMalformedDate() throws Exception {
        mockMvc.perform(get("/api/v1/payments/date")
                .param("startDate", "31/12/2026")
                .param("endDate", "2026-12-31"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/payments/date").param("startDate", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/v1/payments/date should return 500 on service error")
    void shouldReturnServerErrorOnDateRangeQuery() throws Exception {
        when(queryPaymentsUseCase.findByDateRange(any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new RuntimeException("Query error"));

        mockMvc.perform(get("/api/v1/payments/date")
                .param("startDate", "2026-01-01")
                .param("endDate", "2026-12-31"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("POST /api/v1/payments should return 201 when the payment is created")
    void shouldCreatePaymentViaJson() throws Exception {
        when(processPaymentUseCase.process(any(ProcessPaymentCommand.class))).thenReturn(buildPayment());

        String json = """
                {
                    "idBudget": 10,
                    "amount": 500.0,
                    "date": "2026-06-16",
                    "notes": "Test payment"
                }
                """;

        mockMvc.perform(post("/api/v1/payments")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/payments/1"))
                .andExpect(jsonPath("$.idPayment").value(1));

        ArgumentCaptor<ProcessPaymentCommand> command = ArgumentCaptor.forClass(ProcessPaymentCommand.class);
        verify(processPaymentUseCase, times(1)).process(command.capture());
        assertThat(command.getValue().budgetId()).isEqualTo(10);
        assertThat(command.getValue().amount()).isEqualByComparingTo(new java.math.BigDecimal("500.0"));
        assertThat(command.getValue().date()).isNotNull();
        assertThat(command.getValue().notes()).isEqualTo("Test payment");
    }

    @Test
    @DisplayName("POST /api/v1/payments should return the associated budget when creating a payment")
    void shouldReturnBudgetWhenCreatingPayment() throws Exception {
        when(processPaymentUseCase.process(any(ProcessPaymentCommand.class))).thenReturn(buildPayment());

        String json = """
                {
                    "idBudget": 10,
                    "amount": 500.0,
                    "date": "2026-06-16",
                    "notes": "Test payment"
                }
                """;

        mockMvc.perform(post("/api/v1/payments")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idBudget").value(10));
    }

    @Test
    @DisplayName("POST /api/v1/payments should return 400 on validation error")
    void shouldReturn400OnCreateValidationError() throws Exception {
        when(processPaymentUseCase.process(any(ProcessPaymentCommand.class)))
                .thenThrow(new IllegalArgumentException("Invalid amount"));

        String json = """
                {
                    "idBudget": 10,
                    "amount": 100.0,
                    "date": "2026-06-16",
                    "notes": "Rejected by the use case"
                }
                """;

        mockMvc.perform(post("/api/v1/payments")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/payments should return 409 when the amount exceeds the pending balance")
    void shouldReturn409WhenAmountExceedsPendingBalance() throws Exception {
        when(processPaymentUseCase.process(any(ProcessPaymentCommand.class)))
                .thenThrow(new BudgetRuleViolationException(10, BudgetRule.PAYMENT_ABOVE_BALANCE));

        String json = """
                {
                    "idBudget": 10,
                    "amount": 999999.0,
                    "date": "2026-06-16",
                    "notes": "Overpay"
                }
                """;

        mockMvc.perform(post("/api/v1/payments")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.details.rule").value("PAYMENT_ABOVE_BALANCE"));
    }

    @Test
    @DisplayName("PUT /api/v1/payments/{id} returns 409 with the standard error body when the edit exceeds the balance")
    void shouldReturn409BodyWhenEditedAmountExceedsPendingBalance() throws Exception {
        when(editPaymentUseCase.edit(any(EditPaymentCommand.class)))
                .thenThrow(new BudgetRuleViolationException(10, BudgetRule.PAYMENT_ABOVE_BALANCE));

        mockMvc.perform(put("/api/v1/payments/1")
                .contentType("application/json")
                .content("""
                        {
                            "amount": 999.0,
                            "date": "2026-06-16",
                            "notes": "Overpay edit"
                        }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.details.rule").value("PAYMENT_ABOVE_BALANCE"));
    }

    @Test
    @DisplayName("POST /api/v1/payments should return 500 on service error")
    void shouldReturn500OnCreateServiceError() throws Exception {
        when(processPaymentUseCase.process(any(ProcessPaymentCommand.class)))
                .thenThrow(new RuntimeException("DB error"));

        String json = """
                {
                    "idBudget": 10,
                    "amount": 500.0,
                    "date": "2026-06-16",
                    "notes": "Test"
                }
                """;

        mockMvc.perform(post("/api/v1/payments")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("POST /api/v1/payments/params should be absent (unused create surface removed)")
    void shouldNotExposePaymentParamsCreateRoute() throws Exception {
        int statusCode = mockMvc.perform(post("/api/v1/payments/params")
                .param("idBudget", "10")
                .param("amount", "500.0")
                .param("date", "2026-06-16")
                .param("notes", "Test payment"))
                .andReturn()
                .getResponse()
                .getStatus();

        // No matching create handler: standalone MockMvc reports 405; full stack may 404.
        assertThat(statusCode).isIn(404, 405);
        verify(processPaymentUseCase, times(0)).process(any(ProcessPaymentCommand.class));
    }

    @Test
    @DisplayName("PUT /api/v1/payments/{id} should return 200 when updated")
    void shouldUpdatePayment() throws Exception {
        when(editPaymentUseCase.edit(any(EditPaymentCommand.class))).thenReturn(buildPayment());

        String json = """
                {
                    "amount": 600.0,
                    "date": "2026-06-16",
                    "notes": "Updated"
                }
                """;

        mockMvc.perform(put("/api/v1/payments/1")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPayment").value(1));

        ArgumentCaptor<EditPaymentCommand> command = ArgumentCaptor.forClass(EditPaymentCommand.class);
        verify(editPaymentUseCase).edit(command.capture());
        assertThat(command.getValue().paymentId()).isEqualTo(1);
        assertThat(command.getValue().amount()).isEqualByComparingTo(new java.math.BigDecimal("600.0"));
        assertThat(command.getValue().date()).isNotNull();
        assertThat(command.getValue().notes()).isEqualTo("Updated");
    }

    @Test
    @DisplayName("PUT /api/v1/payments/{id} returns 400 when use case rejects amount (#1921)")
    void shouldReturn400WhenUseCaseRejectsAmount() throws Exception {
        when(editPaymentUseCase.edit(any(EditPaymentCommand.class)))
                .thenThrow(new IllegalArgumentException("The payment amount must be greater than zero"));

        mockMvc.perform(put("/api/v1/payments/1")
                .contentType("application/json")
                .content("""
                        {
                            "amount": 600.0,
                            "notes": "Updated"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/v1/payments/{id} should return 404 when the payment is not found")
    void shouldReturn404OnUpdateNotFound() throws Exception {
        when(editPaymentUseCase.edit(any(EditPaymentCommand.class)))
                .thenThrow(new IllegalArgumentException("Payment not found"));

        String json = """
                {
                    "amount": 600.0,
                    "date": "2026-06-16",
                    "notes": "Updated"
                }
                """;

        mockMvc.perform(put("/api/v1/payments/999")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /api/v1/payments/{id} should return 500 on service error")
    void shouldReturn500OnUpdateError() throws Exception {
        when(editPaymentUseCase.edit(any(EditPaymentCommand.class)))
                .thenThrow(new RuntimeException("DB error"));

        String json = """
                {
                    "amount": 600.0,
                    "date": "2026-06-16",
                    "notes": "Updated"
                }
                """;

        mockMvc.perform(put("/api/v1/payments/1")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("DELETE /api/v1/payments/{id} should return 200 when deleted")
    void shouldDeletePayment() throws Exception {
        doNothing().when(deletePaymentUseCase).delete(1);
        mockMvc.perform(delete("/api/v1/payments/1"))
                .andExpect(status().isNoContent());
        verify(deletePaymentUseCase, times(1)).delete(1);
    }

    @Test
    @DisplayName("DELETE /api/v1/payments/{id} should return 404 when the payment is not found")
    void shouldReturn404OnDeleteNotFound() throws Exception {
        doThrow(new IllegalArgumentException("Payment not found")).when(deletePaymentUseCase).delete(999);
        mockMvc.perform(delete("/api/v1/payments/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/v1/payments/{id} should return 500 on service error")
    void shouldReturn500OnDeleteError() throws Exception {
        doThrow(new RuntimeException("DB error")).when(deletePaymentUseCase).delete(anyInt());
        mockMvc.perform(delete("/api/v1/payments/1"))
                .andExpect(status().isInternalServerError());
    }

    @ParameterizedTest(name = "POST /api/v1/payments with {0} returns 400")
    @ValueSource(strings = {
        "{\"amount\": 100.0}",
        "{\"idBudget\": 10}",
        "{\"idBudget\": 10, \"amount\": 0}",
        "{\"idBudget\": 10, \"amount\": -100.0}"
    })
    @DisplayName("shouldRejectInvalidCreateBeforeCallingUseCase (issue #655)")
    void shouldRejectInvalidCreateBeforeCallingUseCase(String json) throws Exception {
        mockMvc.perform(post("/api/v1/payments")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isBadRequest());

        verify(processPaymentUseCase, times(0)).process(any(ProcessPaymentCommand.class));
    }

    @ParameterizedTest(name = "PUT /api/v1/payments/1 with amount {0} returns 400, not 404")
    @ValueSource(strings = {"0", "-50.0"})
    @DisplayName("shouldRejectNonPositiveAmountOnUpdate (issue #655)")
    void shouldRejectNonPositiveAmountOnUpdate(String amount) throws Exception {
        mockMvc.perform(put("/api/v1/payments/1")
                .contentType("application/json")
                .content("{\"amount\": " + amount + ", \"notes\": \"x\"}"))
                .andExpect(status().isBadRequest());

        verify(editPaymentUseCase, times(0)).edit(any(EditPaymentCommand.class));
    }

    @Test
    @DisplayName("PUT /api/v1/payments/{id} without amount keeps the partial update (issue #655)")
    void shouldAllowUpdateWithoutAmount() throws Exception {
        when(editPaymentUseCase.edit(any(EditPaymentCommand.class))).thenReturn(buildPayment());

        mockMvc.perform(put("/api/v1/payments/1")
                .contentType("application/json")
                .content("{\"notes\": \"notes only\"}"))
                .andExpect(status().isOk());
    }
}
