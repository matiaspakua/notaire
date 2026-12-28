package com.licensis.notaire.adapter.out.persistence.budget;

import com.licensis.notaire.application.port.out.budget.BudgetMoneyPort;
import com.licensis.notaire.domain.payment.BudgetMoneyRules;
import com.licensis.notaire.domain.payment.BudgetMoneyState;
import com.licensis.notaire.domain.payment.BudgetRule;
import com.licensis.notaire.domain.payment.Money;
import com.licensis.notaire.exception.BudgetRuleViolationException;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs a money write on one or more budgets (issue #2616): lock in ascending id
 * order, read status, lines and total, write, flush, read again, apply the rules,
 * and roll back on a refusal. Joins a transaction that is already open.
 */
@Component
public class BudgetMoneyGuard {

    private final BudgetMoneyPort budgets;
    private final EntityManager entityManager;

    public BudgetMoneyGuard(BudgetMoneyPort budgets, EntityManager entityManager) {
        this.budgets = budgets;
        this.entityManager = entityManager;
    }

    @Transactional
    public <T> T write(Collection<Integer> budgetIds, Supplier<T> action) {
        List<Integer> ids = ordered(budgetIds);
        lock(ids);
        Map<Integer, BudgetMoneyState> before = snapshot(ids);
        T result = action.get();
        entityManager.flush();
        entityManager.clear();
        Map<Integer, BudgetMoneyState> after = snapshot(ids);
        for (Integer id : ids) {
            apply(before.get(id), after.get(id));
        }
        return result;
    }

    @Transactional
    public void write(Collection<Integer> budgetIds, Runnable action) {
        write(budgetIds, () -> {
            action.run();
            return null;
        });
    }

    @Transactional
    public void deleteBudget(Integer budgetId, Runnable action) {
        lock(List.of(budgetId));
        if (budgets.paymentCount(budgetId) > 0) {
            throw new BudgetRuleViolationException(budgetId, BudgetRule.BUDGET_HAS_PAYMENTS);
        }
        action.run();
    }

    public void lockBudgets(Collection<Integer> budgetIds) {
        lock(ordered(budgetIds));
    }

    /**
     * Locks every budget of a person, refuses if any has a payment, then deletes
     * the person in the same transaction (issue #2616).
     */
    @Transactional
    public void deletePerson(Collection<Integer> budgetIds, Runnable deletePerson) {
        List<Integer> ids = ordered(budgetIds);
        lock(ids);
        for (Integer id : ids) {
            if (budgets.paymentCount(id) > 0) {
                throw new BudgetRuleViolationException(id, BudgetRule.BUDGET_HAS_PAYMENTS);
            }
        }
        deletePerson.run();
    }

    private void lock(List<Integer> ids) {
        for (Integer id : ids) {
            budgets.lock(id);
            entityManager.flush();
        }
    }

    private Map<Integer, BudgetMoneyState> snapshot(List<Integer> ids) {
        Map<Integer, BudgetMoneyState> snapshots = new LinkedHashMap<>();
        for (Integer id : ids) {
            snapshots.put(id, budgets.read(id));
        }
        return snapshots;
    }

    private void apply(BudgetMoneyState before, BudgetMoneyState after) {
        if (before == null || after == null) {
            return;
        }
        if (BudgetMoneyRules.itemsAreFixed(before.status(), after.status()) && itemsChanged(before, after)) {
            throw new BudgetRuleViolationException(after.id(), BudgetRule.AGREED_BUDGET_FIXED);
        }
        if (BudgetMoneyRules.itemsAreFixed(before.status(), after.status())
                && after.items().isEmpty()
                && !sameAmount(before.propertyAmount(), after.propertyAmount())) {
            throw new BudgetRuleViolationException(after.id(), BudgetRule.AGREED_BUDGET_FIXED);
        }
        if (!BudgetMoneyRules.totalDropFitsPaid(before.total(), after.total(), after.paid())) {
            throw new BudgetRuleViolationException(after.id(), BudgetRule.TOTAL_BELOW_PAID);
        }
    }

    private static boolean itemsChanged(BudgetMoneyState before, BudgetMoneyState after) {
        if (before.items().size() != after.items().size()) {
            return true;
        }
        for (int i = 0; i < before.items().size(); i++) {
            if (!before.items().get(i).sameMoney(after.items().get(i))) {
                return true;
            }
        }
        return false;
    }

    private static List<Integer> ordered(Collection<Integer> budgetIds) {
        return budgetIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
    }

    private static boolean sameAmount(BigDecimal left, BigDecimal right) {
        return Money.nullToZero(left).compareTo(Money.nullToZero(right)) == 0;
    }
}
