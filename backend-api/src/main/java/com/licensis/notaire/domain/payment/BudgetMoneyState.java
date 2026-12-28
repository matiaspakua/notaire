package com.licensis.notaire.domain.payment;

import java.math.BigDecimal;
import java.util.List;

/**
 * Snapshot of a budget's money used by the write guard (issue #2616).
 * Framework-free: status, lines, paid sum and total, without the JPA aggregate.
 */
public record BudgetMoneyState(
        Integer id,
        String status,
        BigDecimal propertyAmount,
        BigDecimal total,
        BigDecimal paid,
        List<ItemMoney> items) {

    public BudgetMoneyState {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public record ItemMoney(Integer id, BigDecimal value, Integer percentage, boolean discount) {
        public boolean sameMoney(ItemMoney other) {
            return java.util.Objects.equals(id, other.id)
                    && Money.nullToZero(value).compareTo(Money.nullToZero(other.value)) == 0
                    && java.util.Objects.equals(percentage, other.percentage)
                    && discount == other.discount;
        }
    }
}
