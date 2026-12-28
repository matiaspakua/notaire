package com.licensis.notaire.domain.payment;

/**
 * Stable codes of the four budget money rules (issue #2616). Each refusal
 * answers 409 with the sentence of the rule and the code in {@code details.rule}.
 */
public enum BudgetRule {
    PAYMENT_ABOVE_BALANCE("The payment cannot exceed the outstanding balance"),
    AGREED_BUDGET_FIXED("The items of an agreed budget cannot be changed until it is reopened"),
    TOTAL_BELOW_PAID("The budget total cannot fall below the amount already paid"),
    BUDGET_HAS_PAYMENTS("A budget with payments cannot be deleted");

    private final String message;

    BudgetRule(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
