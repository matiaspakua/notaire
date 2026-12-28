package com.licensis.notaire.application.usecase.payment;

import com.licensis.notaire.application.port.in.payment.BudgetSummary;
import com.licensis.notaire.application.port.in.payment.GetBudgetSummaryUseCase;
import com.licensis.notaire.application.port.in.payment.QueryPaymentsUseCase;
import com.licensis.notaire.application.port.out.payment.BudgetDescriptor;
import com.licensis.notaire.application.port.out.payment.BudgetLookupPort;
import com.licensis.notaire.domain.payment.BudgetCharges;
import com.licensis.notaire.domain.payment.Money;
import com.licensis.notaire.domain.payment.PaymentDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * CU47 "Look up a payment": assembles the financial summary of a budget.
 *
 * <p>Total and paid sum come from one reading of the budget. The balance is
 * total minus paid (issue #2616).
 */
@Service
public class BudgetSummaryService implements GetBudgetSummaryUseCase {

    private final BudgetLookupPort budgets;
    private final QueryPaymentsUseCase paymentQueries;

    public BudgetSummaryService(BudgetLookupPort budgets, QueryPaymentsUseCase paymentQueries) {
        this.budgets = budgets;
        this.paymentQueries = paymentQueries;
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetSummary summary(Integer budgetId) {
        BudgetDescriptor descriptor = budgets.findDescriptor(budgetId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Budget not found with ID: " + budgetId));
        BudgetCharges charges = budgets.findCharges(budgetId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Budget not found with ID: " + budgetId));

        List<PaymentDetails> payments = paymentQueries.findByBudget(budgetId);
        BigDecimal totalPaid = payments.stream()
                .map(PaymentDetails::amount)
                .map(Money::nullToZero)
                .reduce(Money.zero(), BigDecimal::add);
        BigDecimal total = charges.total();
        BigDecimal pendingBalance = charges.pendingBalanceAfter(totalPaid);

        return new BudgetSummary(
                descriptor.budgetId(),
                descriptor.budgetNumber(),
                descriptor.managementId(),
                descriptor.managementNumber(),
                descriptor.managementHeading(),
                total,
                pendingBalance,
                payments);
    }
}
