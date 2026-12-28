package com.licensis.notaire.application.usecase.payment;


import com.licensis.notaire.application.port.in.payment.EditPaymentCommand;
import com.licensis.notaire.domain.payment.PaymentDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for editing a registered payment (CU15), covering the partial-update
 * semantics where a null field means "leave unchanged".
 */
@DisplayName("EditPaymentService (CU15)")
class EditPaymentServiceTest {

    private InMemoryPaymentRepository payments;
    private InMemoryBudgetLookup budgets;
    private EditPaymentService editPayment;
    private PaymentDetails existing;

    @BeforeEach
    void setUp() {
        payments = new InMemoryPaymentRepository();
        budgets = new InMemoryBudgetLookup();
        budgets.given(10, new com.licensis.notaire.domain.payment.BudgetCharges(
                java.util.List.of(com.licensis.notaire.domain.payment.ChargeLine.charge(
                        new java.math.BigDecimal("1000"), null)),
                null,
                java.math.BigDecimal.ZERO));
        editPayment = new EditPaymentService(payments, budgets);
        existing = payments.given(new PaymentDetails(1, 10, new java.math.BigDecimal("500"), LocalDate.now(), "EFECTIVO", "Original"));
    }

    @Test
    @DisplayName("Should update the amount when a new one is supplied")
    void shouldUpdateAmount() {
        PaymentDetails updated = editPayment.edit(
                new EditPaymentCommand(existing.id(), new java.math.BigDecimal("750"), null, null, null));

        assertThat(updated.amount()).isEqualByComparingTo(new java.math.BigDecimal("750"));
    }

    @Test
    @DisplayName("Should leave untouched every field left null")
    void shouldLeaveNullFieldsUnchanged() {
        PaymentDetails updated = editPayment.edit(
                new EditPaymentCommand(existing.id(), new java.math.BigDecimal("750"), null, null, null));

        assertThat(updated.notes()).isEqualTo("Original");
        assertThat(updated.paymentMethod()).isEqualTo("EFECTIVO");
        assertThat(updated.date()).isEqualTo(existing.date());
    }

    @Test
    @DisplayName("Should update notes, date and payment method when supplied")
    void shouldUpdateRemainingFields() {
        LocalDate newDate = java.time.Instant.ofEpochMilli(0L).atZone(java.time.ZoneOffset.UTC).toLocalDate();

        PaymentDetails updated = editPayment.edit(
                new EditPaymentCommand(existing.id(), null, newDate, "Corrected", "TRANSFERENCIA"));

        assertThat(updated.notes()).isEqualTo("Corrected");
        assertThat(updated.paymentMethod()).isEqualTo("TRANSFERENCIA");
        assertThat(updated.date()).isEqualTo(newDate);
        assertThat(updated.amount()).isEqualByComparingTo(new java.math.BigDecimal("500"));
    }

    @Test
    @DisplayName("Should reject a zero or negative amount")
    void shouldRejectNonPositiveAmount() {
        assertThatThrownBy(() -> editPayment.edit(new EditPaymentCommand(existing.id(), new java.math.BigDecimal("0"), null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The payment amount must be greater than zero");

        assertThatThrownBy(() -> editPayment.edit(new EditPaymentCommand(existing.id(), new java.math.BigDecimal("-5"), null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The payment amount must be greater than zero");
    }

    @Test
    @DisplayName("Should reject editing a payment that does not exist")
    void shouldRejectUnknownPayment() {
        assertThatThrownBy(() -> editPayment.edit(new EditPaymentCommand(999, new java.math.BigDecimal("100"), null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Payment not found with ID: 999");
    }

    @Test
    @DisplayName("editingThe30OfABudgetPaid40And30To60LeavesTheOldAmountOutOfTheSum")
    void editingThe30OfABudgetPaid40And30To60LeavesTheOldAmountOutOfTheSum() {
        payments.given(new PaymentDetails(2, 10, new java.math.BigDecimal("40"), LocalDate.now(), "EFECTIVO", "First"));
        PaymentDetails thirty = payments.given(
                new PaymentDetails(3, 10, new java.math.BigDecimal("30"), LocalDate.now(), "EFECTIVO", "Second"));

        PaymentDetails updated = editPayment.edit(
                new EditPaymentCommand(thirty.id(), new java.math.BigDecimal("60"), null, null, null));

        assertThat(updated.amount()).isEqualByComparingTo(new java.math.BigDecimal("60"));
    }

    @Test
    @DisplayName("editingAPaymentAboveTheBalanceIsRefused")
    void editingAPaymentAboveTheBalanceIsRefused() {
        assertThatThrownBy(() -> editPayment.edit(
                new EditPaymentCommand(existing.id(), new java.math.BigDecimal("1001"), null, null, null)))
                .hasMessageContaining("cannot exceed the outstanding balance");
        assertThat(payments.findById(existing.id()).orElseThrow().amount())
                .isEqualByComparingTo(new java.math.BigDecimal("500"));
    }

    @Test
    @DisplayName("Should reject an unknown payment before validating the amount")
    void shouldCheckExistenceBeforeAmount() {
        assertThatThrownBy(() -> editPayment.edit(new EditPaymentCommand(999, new java.math.BigDecimal("-1"), null, null, null)))
                .hasMessage("Payment not found with ID: 999");
    }
}
