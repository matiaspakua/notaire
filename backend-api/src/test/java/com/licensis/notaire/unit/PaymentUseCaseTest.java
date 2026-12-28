package com.licensis.notaire.unit;


import com.licensis.notaire.adapter.out.persistence.payment.BudgetLookupAdapter;
import com.licensis.notaire.adapter.out.persistence.payment.PaymentPersistenceAdapter;
import com.licensis.notaire.application.port.in.payment.EditPaymentCommand;
import com.licensis.notaire.application.port.in.payment.ProcessPaymentCommand;
import com.licensis.notaire.application.usecase.payment.DeletePaymentService;
import com.licensis.notaire.application.usecase.payment.EditPaymentService;
import com.licensis.notaire.application.usecase.payment.PaymentQueryService;
import com.licensis.notaire.application.usecase.payment.PaymentStatusService;
import com.licensis.notaire.application.usecase.payment.ProcessPaymentService;
import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.Item;
import com.licensis.notaire.business.Payment;
import com.licensis.notaire.domain.payment.PaymentDetails;
import com.licensis.notaire.domain.item.TypeItem;
import com.licensis.notaire.exception.BudgetRuleViolationException;
import com.licensis.notaire.repository.BudgetRepository;
import com.licensis.notaire.repository.PaymentRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Behavioural tests for the CU15 / CU47 payment use cases (ADR-021).
 *
 * <p>Formerly {@code unit.PaymentServiceTest}: the business expectations are unchanged,
 * the use cases are now exercised through their outbound adapters over mocked Spring
 * Data repositories.
 */
@RequirementCoverage({"CU15", "CU47"})
@DisplayName("PaymentService Tests")
@ExtendWith(MockitoExtension.class)
class PaymentUseCaseTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private ProcedureRepository procedureRepository;

    private ProcessPaymentService processPayment;
    private EditPaymentService editPayment;
    private DeletePaymentService deletePayment;
    private PaymentQueryService paymentQueries;
    private PaymentStatusService paymentStatus;

    private Budget testBudget;

    @BeforeEach
    void setUp() {
        PaymentPersistenceAdapter payments = new PaymentPersistenceAdapter(paymentRepository, budgetRepository);
        BudgetLookupAdapter budgets = new BudgetLookupAdapter(budgetRepository, procedureRepository);

        processPayment = new ProcessPaymentService(payments, budgets,
                new com.licensis.notaire.application.calendar.OfficeCalendar(java.time.Instant::now));
        editPayment = new EditPaymentService(payments, budgets);
        deletePayment = new DeletePaymentService(payments);
        paymentQueries = new PaymentQueryService(payments);
        paymentStatus = new PaymentStatusService(payments, budgets);

        testBudget = new Budget();
        testBudget.setIdBudget(1);
        testBudget.setPropertyAmount(new java.math.BigDecimal("10000.00"));
    }

    private ProcessPaymentCommand command(Integer budgetId, java.math.BigDecimal amount, LocalDate date, String notes) {
        return new ProcessPaymentCommand(budgetId, amount, date, notes, null);
    }

    @Nested
    @DisplayName("CU15 - Process payment")
    class ProcessPaymentTests {

        @Test
        @DisplayName("Should process payment successfully with valid data")
        void shouldProcessPaymentSuccessfully() {
            // Arrange
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("3000.00"));

            Payment savedPayment = new Payment();
            savedPayment.setIdPayment(1);
            savedPayment.setAmount(new java.math.BigDecimal("2000.00"));
            savedPayment.setDate(LocalDate.now());
            savedPayment.setBudget(testBudget);
            when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);

            // Act
            PaymentDetails result = processPayment.process(command(1, new java.math.BigDecimal("2000.00"), LocalDate.now(), "Partial payment"));

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.amount()).isEqualByComparingTo(new java.math.BigDecimal("2000.00"));
            assertThat(result.budgetId()).isEqualTo(testBudget.getIdBudget());
            verify(paymentRepository).save(any(Payment.class));
        }

        @Test
        @DisplayName("Should throw exception when budget not found")
        void shouldThrowExceptionWhenBudgetNotFound() {
            // Arrange
            when(budgetRepository.lockById(999)).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> processPayment.process(command(999, new java.math.BigDecimal("1000.00"), LocalDate.now(), "Test")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Budget not found");
        }

        @Test
        @DisplayName("Should throw exception when amount is zero")
        void shouldThrowExceptionWhenAmountIsZero() {
            // Arrange
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));

            // Act & Assert
            assertThatThrownBy(() -> processPayment.process(command(1, new java.math.BigDecimal("0.00"), LocalDate.now(), "Test")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("The payment amount must be greater than zero");
        }

        @Test
        @DisplayName("Should throw exception when amount is negative")
        void shouldThrowExceptionWhenAmountIsNegative() {
            // Arrange
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));

            // Act & Assert
            assertThatThrownBy(() -> processPayment.process(command(1, new java.math.BigDecimal("-500.00"), LocalDate.now(), "Test")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("The payment amount must be greater than zero");
        }

        @Test
        @DisplayName("Should throw exception when amount is null")
        void shouldThrowExceptionWhenAmountIsNull() {
            // Arrange
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));

            // Act & Assert
            assertThatThrownBy(() -> processPayment.process(command(1, null, LocalDate.now(), "Test")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("The payment amount must be greater than zero");
        }

        @Test
        @DisplayName("Should use current date when date is null")
        void shouldUseCurrentDateWhenDateIsNull() {
            // Arrange
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("0"));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            PaymentDetails result = processPayment.process(command(1, new java.math.BigDecimal("1000.00"), null, "Test"));

            // Assert
            assertThat(result.date()).isNotNull();
            assertThat(result.date()).isEqualTo(
                    new com.licensis.notaire.application.calendar.OfficeCalendar(java.time.Instant::now).today());
        }

        @Test
        @DisplayName("Should calculate pending balance correctly")
        void shouldCalculatePendingBalanceCorrectly() {
            // Arrange
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("4000.00"));

            // Act
            java.math.BigDecimal pendingBalance = paymentStatus.pendingBalance(1);

            // Assert
            assertThat(pendingBalance).isEqualByComparingTo(new java.math.BigDecimal("6000.00"));
        }

        @Test
        @DisplayName("Should return full amount when no payments exist")
        void shouldReturnFullAmountWhenNoPaymentsExist() {
            // Arrange
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(null);

            // Act
            java.math.BigDecimal pendingBalance = paymentStatus.pendingBalance(1);

            // Assert
            assertThat(pendingBalance).isEqualByComparingTo(new java.math.BigDecimal("10000.00"));
        }
    }

    @Nested
    @DisplayName("CU47 - Query payment")
    class QueryPaymentTests {

        @Test
        @DisplayName("Should return the payment when a valid id is provided")
        void shouldReturnPaymentWhenValidIdProvided() {
            // Arrange
            Payment expectedPayment = new Payment();
            expectedPayment.setIdPayment(1);
            expectedPayment.setAmount(new java.math.BigDecimal("5000.00"));
            when(paymentRepository.findById(1)).thenReturn(Optional.of(expectedPayment));

            // Act
            Optional<PaymentDetails> result = paymentQueries.findById(1);

            // Assert
            assertThat(result).isPresent();
            assertThat(result.get().id()).isEqualTo(1);
            assertThat(result.get().amount()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
        }

        @Test
        @DisplayName("Should return empty when the payment is not found")
        void shouldReturnEmptyWhenPaymentNotFound() {
            // Arrange
            when(paymentRepository.findById(999)).thenReturn(Optional.empty());

            // Act
            Optional<PaymentDetails> result = paymentQueries.findById(999);

            // Assert
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("Find payments operations")
    class FindPaymentsTests {

        @Test
        @DisplayName("Should find all payments by budget ID")
        void shouldFindAllPaymentsByBudgetId() {
            // Arrange
            List<Payment> expectedPayments = List.of(
                    createPayment(1, new java.math.BigDecimal("1000.00")),
                    createPayment(2, new java.math.BigDecimal("2000.00"))
            );
            when(paymentRepository.findByFkIdBudgetIdBudget(1)).thenReturn(expectedPayments);

            // Act
            List<PaymentDetails> result = paymentQueries.findByBudget(1);

            // Assert
            assertThat(result).hasSize(2);
            assertThat(result).extracting(PaymentDetails::id).containsExactly(1, 2);
        }

        @Test
        @DisplayName("Should find all payments")
        void shouldFindAllPayments() {
            // Arrange
            List<Payment> expectedPayments = List.of(
                    createPayment(1, new java.math.BigDecimal("1000.00")),
                    createPayment(2, new java.math.BigDecimal("2000.00")),
                    createPayment(3, new java.math.BigDecimal("3000.00"))
            );
            when(paymentRepository.findAll()).thenReturn(expectedPayments);

            // Act
            List<PaymentDetails> result = paymentQueries.findAll();

            // Assert
            assertThat(result).hasSize(3);
        }

        @Test
        @DisplayName("Should delete the payment")
        void shouldDeletePaymentSuccessfully() {
            // Arrange
            when(paymentRepository.existsById(1)).thenReturn(true);

            // Act
            deletePayment.delete(1);

            // Assert
            verify(paymentRepository).deleteById(1);
        }

        @Test
        @DisplayName("Should throw exception when deleting a payment that does not exist")
        void shouldThrowExceptionWhenDeletingNonExistentPayment() {
            // Arrange
            when(paymentRepository.existsById(999)).thenReturn(false);

            // Act & Assert
            assertThatThrownBy(() -> deletePayment.delete(999))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Payment not found");
        }

        private Payment createPayment(Integer id, java.math.BigDecimal amount) {
            Payment payment = new Payment();
            payment.setIdPayment(id);
            payment.setAmount(amount);
            payment.setDate(LocalDate.now());
            return payment;
        }
    }

    @Nested
    @DisplayName("paymentMethod persistence")
    class PaymentMethodTests {

        @Test
        @DisplayName("Should persist paymentMethod when processing a payment")
        void shouldPersistPaymentMethodWhenProcessingPayment() {
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("0"));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

            PaymentDetails result = processPayment.process(
                    new ProcessPaymentCommand(1, new java.math.BigDecimal("2000.00"), LocalDate.now(), "Partial payment", "Efectivo"));

            assertThat(result.paymentMethod()).isEqualTo("Efectivo");
        }

        @Test
        @DisplayName("Should allow null paymentMethod when processing a payment")
        void shouldAllowNullPaymentMethodOnProcessingPayment() {
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("0"));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

            PaymentDetails result = processPayment.process(command(1, new java.math.BigDecimal("2000.00"), LocalDate.now(), "Partial payment"));

            assertThat(result.paymentMethod()).isNull();
        }

        @Test
        @DisplayName("Should update paymentMethod when editing a payment")
        void shouldUpdatePaymentMethodWhenEditingPayment() {
            Payment existing = new Payment();
            existing.setIdPayment(1);
            existing.setAmount(new java.math.BigDecimal("1000"));
            existing.setDate(LocalDate.now());
            existing.setPaymentMethod("Efectivo");
            existing.setBudget(testBudget);
            when(paymentRepository.findById(1)).thenReturn(Optional.of(existing));
            when(budgetRepository.lockById(1)).thenReturn(Optional.of(testBudget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(testBudget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("1000"));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

            PaymentDetails result = editPayment.edit(
                    new EditPaymentCommand(1, new java.math.BigDecimal("1000"), LocalDate.now(), "Edited", "Transferencia"));

            assertThat(result.paymentMethod()).isEqualTo("Transferencia");
        }

        @Test
        @DisplayName("Should throw when editing paymentMethod of a payment that does not exist")
        void shouldThrowWhenEditingPaymentMethodOfMissingPayment() {
            when(paymentRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> editPayment.edit(
                    new EditPaymentCommand(999, new java.math.BigDecimal("1000"), LocalDate.now(), "Test", "Efectivo")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Payment not found");

            verify(paymentRepository, never()).save(any(Payment.class));
        }
    }

    @Nested
    @DisplayName("Overpayment Validation (Issue #848)")
    class OverpaymentValidationTests {

        @Test
        @DisplayName("Should reject payment that exceeds the pending balance")
        void shouldRejectPaymentExceedingPendingBalance() {
            Budget budget = new Budget();
            budget.setIdBudget(1);
            budget.setPropertyAmount(new java.math.BigDecimal("50000"));

            when(budgetRepository.lockById(1)).thenReturn(Optional.of(budget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(budget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("30000")); // Already paid 30k

            // Balance = 50k - 30k = 20k, trying to pay 25k should fail
            assertThatThrownBy(() -> processPayment.process(command(1, new java.math.BigDecimal("25000"), LocalDate.now(), "Overpay attempt")))
                    .isInstanceOf(BudgetRuleViolationException.class)
                    .hasMessageContaining("cannot exceed the outstanding balance");

            verify(paymentRepository, never()).save(any(Payment.class));
        }

        @Test
        @DisplayName("Should accept payment equal to the pending balance")
        void shouldAcceptPaymentEqualToPendingBalance() {
            Budget budget = new Budget();
            budget.setIdBudget(1);
            budget.setPropertyAmount(new java.math.BigDecimal("50000"));

            when(budgetRepository.lockById(1)).thenReturn(Optional.of(budget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(budget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("30000")); // Already paid 30k
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
                Payment p = inv.getArgument(0);
                p.setIdPayment(1);
                return p;
            });

            // Balance = 50k - 30k = 20k, paying exactly 20k should succeed
            PaymentDetails result = processPayment.process(command(1, new java.math.BigDecimal("20000"), LocalDate.now(), "Exact payment"));

            assertThat(result).isNotNull();
            assertThat(result.amount()).isEqualByComparingTo(new java.math.BigDecimal("20000"));
            verify(paymentRepository).save(any(Payment.class));
        }

        @Test
        @DisplayName("Should accept payment less than the pending balance")
        void shouldAcceptPartialPayment() {
            Budget budget = new Budget();
            budget.setIdBudget(1);
            budget.setPropertyAmount(new java.math.BigDecimal("50000"));

            when(budgetRepository.lockById(1)).thenReturn(Optional.of(budget));
            when(budgetRepository.findById(1)).thenReturn(Optional.of(budget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("30000")); // Already paid 30k
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
                Payment p = inv.getArgument(0);
                p.setIdPayment(1);
                return p;
            });

            // Balance = 50k - 30k = 20k, paying 15k should succeed
            PaymentDetails result = processPayment.process(command(1, new java.math.BigDecimal("15000"), LocalDate.now(), "Partial payment"));

            assertThat(result).isNotNull();
            assertThat(result.amount()).isEqualByComparingTo(new java.math.BigDecimal("15000"));
            verify(paymentRepository).save(any(Payment.class));
        }
    }

    @Nested
    @DisplayName("Discounts and surcharges on the total (Issue #822)")
    class DiscountsAndSurchargesTests {

        private Item buildItem(TypeItem type, java.math.BigDecimal value) {
            Item item = new Item();
            item.setName("Test item");
            item.setValue(value);
            item.setType(type);
            return item;
        }

        @Test
        @DisplayName("Should subtract a discount item from the total")
        void shouldSubtractDiscountItemFromTotal() {
            Budget budget = new Budget();
            budget.setIdBudget(1);
            budget.setPropertyAmount(new java.math.BigDecimal("0"));
            budget.setItemList(List.of(
                    buildItem(TypeItem.NORMAL, new java.math.BigDecimal("10000")),
                    buildItem(TypeItem.DESCUENTO, new java.math.BigDecimal("2000"))
            ));

            when(budgetRepository.findById(1)).thenReturn(Optional.of(budget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("0"));

            java.math.BigDecimal pendingBalance = paymentStatus.pendingBalance(1);

            assertThat(pendingBalance).isEqualByComparingTo(new java.math.BigDecimal("8000"));
        }

        @Test
        @DisplayName("Should add a surcharge item to the total")
        void shouldAddSurchargeItemToTotal() {
            Budget budget = new Budget();
            budget.setIdBudget(1);
            budget.setPropertyAmount(new java.math.BigDecimal("0"));
            budget.setItemList(List.of(
                    buildItem(TypeItem.NORMAL, new java.math.BigDecimal("10000")),
                    buildItem(TypeItem.RECARGO, new java.math.BigDecimal("1500"))
            ));

            when(budgetRepository.findById(1)).thenReturn(Optional.of(budget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("0"));

            java.math.BigDecimal pendingBalance = paymentStatus.pendingBalance(1);

            assertThat(pendingBalance).isEqualByComparingTo(new java.math.BigDecimal("11500"));
        }

        @Test
        @DisplayName("Should sum only normal items when there are no discounts or surcharges")
        void shouldSumOnlyNormalItemsWhenNoDiscountsOrSurcharges() {
            Budget budget = new Budget();
            budget.setIdBudget(1);
            budget.setPropertyAmount(new java.math.BigDecimal("0"));
            budget.setItemList(List.of(
                    buildItem(TypeItem.NORMAL, new java.math.BigDecimal("10000")),
                    buildItem(TypeItem.NORMAL, new java.math.BigDecimal("5000"))
            ));

            when(budgetRepository.findById(1)).thenReturn(Optional.of(budget));
            when(paymentRepository.sumAmountByBudgetId(1)).thenReturn(new java.math.BigDecimal("0"));

            java.math.BigDecimal pendingBalance = paymentStatus.pendingBalance(1);

            assertThat(pendingBalance).isEqualByComparingTo(new java.math.BigDecimal("15000"));
        }
    }
}
