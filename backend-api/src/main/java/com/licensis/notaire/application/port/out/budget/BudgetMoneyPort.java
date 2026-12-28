package com.licensis.notaire.application.port.out.budget;

import com.licensis.notaire.domain.payment.BudgetMoneyState;

/**
 * Persistence operations the money guard needs, without exposing JPA types
 * (issue #2616). Implemented by an adapter that already depends on the budget
 * aggregate.
 */
public interface BudgetMoneyPort {

    /**
     * Locks the budget row. Missing budget is a not-found refusal.
     */
    void lock(Integer budgetId);

    /**
     * Reloads status, items in creation order, paid sum and total.
     */
    BudgetMoneyState read(Integer budgetId);

    /**
     * How many payments the budget currently holds.
     */
    long paymentCount(Integer budgetId);
}
