package com.licensis.notaire.domain.payment;

import java.math.BigDecimal;

/**
 * The four money rules of a budget, without a framework (issue #2616).
 *
 * <p>An agreed budget is one whose status is {@code APROBADO} or {@code FACTURADO}.
 * Items stay fixed only while the budget is agreed both before and after the write,
 * so reopening to {@code BORRADOR} or {@code PENDIENTE} frees them. A payment that
 * would raise the paid sum above the total is refused; an overpaid budget may still
 * lower a payment or keep its amount. A write that lowers the total below what is
 * paid is refused; raising the total is accepted.
 */
public final class BudgetMoneyRules {

    private BudgetMoneyRules() {
    }

    public static boolean isAgreed(String status) {
        return "APROBADO".equals(status) || "FACTURADO".equals(status);
    }

    /**
     * Items are fixed only when the budget is agreed before the write and after it.
     */
    public static boolean itemsAreFixed(String before, String after) {
        return isAgreed(before) && isAgreed(after);
    }

    /**
     * A new payment fits when the paid sum plus the amount does not pass the total.
     * An overpaid budget accepts no new payment.
     */
    public static boolean paymentFits(BigDecimal total, BigDecimal paid, BigDecimal amount) {
        BigDecimal safeTotal = Money.nullToZero(total);
        BigDecimal safePaid = Money.nullToZero(paid);
        BigDecimal safeAmount = Money.nullToZero(amount);
        if (safePaid.compareTo(safeTotal) > 0) {
            return safeAmount.signum() < 0;
        }
        return safePaid.add(safeAmount).compareTo(safeTotal) <= 0;
    }

    /**
     * An edit leaves the payment's own old amount out of the sum. When the budget is
     * already overpaid, the payment may be lowered or keep its amount, and may not rise.
     */
    public static boolean editFits(BigDecimal total, BigDecimal paid, BigDecimal oldAmount, BigDecimal newAmount) {
        BigDecimal safeTotal = Money.nullToZero(total);
        BigDecimal safePaid = Money.nullToZero(paid);
        BigDecimal safeOld = Money.nullToZero(oldAmount);
        BigDecimal safeNew = Money.nullToZero(newAmount);
        if (safePaid.compareTo(safeTotal) > 0) {
            return safeNew.compareTo(safeOld) <= 0;
        }
        BigDecimal others = safePaid.subtract(safeOld);
        return others.add(safeNew).compareTo(safeTotal) <= 0;
    }

    /**
     * The total may stay or rise. It may fall only while it stays at or above what is paid.
     */
    public static boolean totalFitsPaid(BigDecimal total, BigDecimal paid) {
        return Money.nullToZero(total).compareTo(Money.nullToZero(paid)) >= 0;
    }

    public static boolean totalDropFitsPaid(BigDecimal beforeTotal, BigDecimal afterTotal, BigDecimal paid) {
        BigDecimal before = Money.nullToZero(beforeTotal);
        BigDecimal after = Money.nullToZero(afterTotal);
        if (after.compareTo(before) >= 0) {
            return true;
        }
        return totalFitsPaid(after, paid);
    }
}
