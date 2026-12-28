package com.licensis.notaire.application.usecase.payment;

import com.licensis.notaire.application.port.in.payment.EditPaymentCommand;
import com.licensis.notaire.application.port.in.payment.EditPaymentUseCase;
import com.licensis.notaire.application.port.out.payment.BudgetLookupPort;
import com.licensis.notaire.application.port.out.payment.PaymentChanges;
import com.licensis.notaire.application.port.out.payment.PaymentRepositoryPort;
import com.licensis.notaire.domain.payment.BudgetCharges;
import com.licensis.notaire.domain.payment.BudgetMoneyRules;
import com.licensis.notaire.domain.payment.BudgetRule;
import com.licensis.notaire.domain.payment.Money;
import com.licensis.notaire.domain.payment.PaymentDetails;
import com.licensis.notaire.exception.BudgetRuleViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Applies a partial edit to an existing payment (CU15). The budget is locked
 * first; an amount that would raise the paid sum above the total is refused,
 * without counting the payment's own old amount (issue #2616).
 */
@Service
public class EditPaymentService implements EditPaymentUseCase {

    private static final Logger log = LoggerFactory.getLogger(EditPaymentService.class);

    private final PaymentRepositoryPort payments;
    private final BudgetLookupPort budgets;

    public EditPaymentService(PaymentRepositoryPort payments, BudgetLookupPort budgets) {
        this.payments = payments;
        this.budgets = budgets;
    }

    @Override
    @Transactional
    public PaymentDetails edit(EditPaymentCommand command) {
        Integer paymentId = command.paymentId();
        log.info("Editing payment with ID: {}", paymentId);

        PaymentDetails existing = payments.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with ID: " + paymentId));

        BigDecimal amount = Money.of(command.amount());
        if (amount != null && amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("The payment amount must be greater than zero");
        }

        Integer budgetId = existing.budgetId();
        BudgetCharges charges = budgets.lockCharges(budgetId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Budget not found with ID: " + budgetId));
        existing = payments.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with ID: " + paymentId));

        if (amount != null) {
            BigDecimal paid = payments.sumAmountByBudgetId(budgetId);
            if (!BudgetMoneyRules.editFits(charges.total(), paid, existing.amount(), amount)) {
                throw new BudgetRuleViolationException(budgetId, BudgetRule.PAYMENT_ABOVE_BALANCE);
            }
        }

        PaymentDetails updated = payments.applyChanges(paymentId, new PaymentChanges(
                amount, command.date(), command.notes(), command.paymentMethod()));

        log.info("Payment updated successfully: ID={}", updated.id());
        return updated;
    }
}
