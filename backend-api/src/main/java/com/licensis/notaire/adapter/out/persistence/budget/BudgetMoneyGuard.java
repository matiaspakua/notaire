package com.licensis.notaire.adapter.out.persistence.budget;

import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.Item;
import com.licensis.notaire.domain.item.TypeItem;
import com.licensis.notaire.domain.payment.BudgetCharges;
import com.licensis.notaire.domain.payment.BudgetMoneyRules;
import com.licensis.notaire.domain.payment.BudgetRule;
import com.licensis.notaire.domain.payment.ChargeLine;
import com.licensis.notaire.domain.payment.Money;
import com.licensis.notaire.exception.BudgetRuleViolationException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.BudgetRepository;
import com.licensis.notaire.repository.ItemRepository;
import com.licensis.notaire.repository.PaymentRepository;
import com.licensis.notaire.repository.SubmittedDocumentRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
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

    private final BudgetRepository budgetRepository;
    private final ItemRepository itemRepository;
    private final PaymentRepository paymentRepository;
    private final SubmittedDocumentRepository submittedDocumentRepository;
    private final EntityManager entityManager;

    public BudgetMoneyGuard(
            BudgetRepository budgetRepository,
            ItemRepository itemRepository,
            PaymentRepository paymentRepository,
            SubmittedDocumentRepository submittedDocumentRepository,
            EntityManager entityManager) {
        this.budgetRepository = budgetRepository;
        this.itemRepository = itemRepository;
        this.paymentRepository = paymentRepository;
        this.submittedDocumentRepository = submittedDocumentRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public <T> T write(Collection<Integer> budgetIds, Supplier<T> action) {
        List<Integer> ids = ordered(budgetIds);
        lock(ids);
        Map<Integer, Snapshot> before = snapshot(ids);
        T result = action.get();
        entityManager.flush();
        entityManager.clear();
        Map<Integer, Snapshot> after = snapshot(ids);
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
        if (paymentRepository.countByFkIdBudgetIdBudget(budgetId) > 0) {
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
            if (paymentRepository.countByFkIdBudgetIdBudget(id) > 0) {
                throw new BudgetRuleViolationException(id, BudgetRule.BUDGET_HAS_PAYMENTS);
            }
        }
        deletePerson.run();
    }

    private void lock(List<Integer> ids) {
        for (Integer id : ids) {
            budgetRepository.lockById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Budget not found with ID: " + id));
            entityManager.flush();
        }
    }

    private Map<Integer, Snapshot> snapshot(List<Integer> ids) {
        Map<Integer, Snapshot> snapshots = new LinkedHashMap<>();
        for (Integer id : ids) {
            Budget budget = budgetRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Budget not found with ID: " + id));
            entityManager.refresh(budget);
            List<Item> items = itemRepository.findByFkIdBudgetIdBudgetOrderByIdItemAsc(id);
            snapshots.put(id, Snapshot.of(budget, items, paid(id), documentCosts(id)));
        }
        return snapshots;
    }

    private void apply(Snapshot before, Snapshot after) {
        if (before == null || after == null) {
            return;
        }
        if (BudgetMoneyRules.itemsAreFixed(before.status, after.status) && itemsChanged(before, after)) {
            throw new BudgetRuleViolationException(after.id, BudgetRule.AGREED_BUDGET_FIXED);
        }
        if (BudgetMoneyRules.itemsAreFixed(before.status, after.status)
                && after.items.isEmpty()
                && !sameAmount(before.propertyAmount, after.propertyAmount)) {
            throw new BudgetRuleViolationException(after.id, BudgetRule.AGREED_BUDGET_FIXED);
        }
        if (!BudgetMoneyRules.totalDropFitsPaid(before.total, after.total, after.paid)) {
            throw new BudgetRuleViolationException(after.id, BudgetRule.TOTAL_BELOW_PAID);
        }
    }

    private static boolean itemsChanged(Snapshot before, Snapshot after) {
        if (before.items.size() != after.items.size()) {
            return true;
        }
        for (int i = 0; i < before.items.size(); i++) {
            if (!before.items.get(i).sameMoney(after.items.get(i))) {
                return true;
            }
        }
        return false;
    }

    private BigDecimal paid(Integer budgetId) {
        return Money.nullToZero(paymentRepository.sumAmountByBudgetId(budgetId));
    }

    private BigDecimal documentCosts(Integer budgetId) {
        return Money.nullToZero(submittedDocumentRepository.sumAmountToPayByBudgetId(budgetId));
    }

    private static List<Integer> ordered(Collection<Integer> budgetIds) {
        return budgetIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
    }

    private static boolean sameAmount(BigDecimal left, BigDecimal right) {
        return Money.nullToZero(left).compareTo(Money.nullToZero(right)) == 0;
    }

    private record ItemSnap(Integer id, BigDecimal value, Integer percentage, TypeItem type) {
        boolean sameMoney(ItemSnap other) {
            return Objects.equals(id, other.id)
                    && Money.nullToZero(value).compareTo(Money.nullToZero(other.value)) == 0
                    && Objects.equals(percentage, other.percentage)
                    && type == other.type;
        }
    }

    private record Snapshot(
            Integer id,
            String status,
            BigDecimal propertyAmount,
            BigDecimal total,
            BigDecimal paid,
            List<ItemSnap> items) {

        static Snapshot of(Budget budget, List<Item> items, BigDecimal paid, BigDecimal documentCosts) {
            List<Item> ordered = items == null ? List.of() : items.stream()
                    .sorted(Comparator.comparing(Item::getIdItem, Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
            List<ChargeLine> lines = new ArrayList<>();
            List<ItemSnap> snaps = new ArrayList<>();
            for (Item item : ordered) {
                lines.add(new ChargeLine(item.getValue(), item.getPercentage(), item.getType() == TypeItem.DESCUENTO));
                snaps.add(new ItemSnap(item.getIdItem(), item.getValue(), item.getPercentage(), item.getType()));
            }
            BudgetCharges charges = new BudgetCharges(lines, budget.getPropertyAmount(), documentCosts);
            return new Snapshot(
                    budget.getIdBudget(),
                    budget.getStatus(),
                    budget.getPropertyAmount(),
                    charges.total(),
                    paid,
                    List.copyOf(snaps));
        }
    }
}
