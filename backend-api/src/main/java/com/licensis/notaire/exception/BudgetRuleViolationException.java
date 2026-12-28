package com.licensis.notaire.exception;

import com.licensis.notaire.domain.payment.BudgetRule;

/**
 * A budget money rule refused the write (issue #2616). Answers 409 with the
 * standard error body. The message is the fixed sentence of the rule and carries
 * no amount, name or other personal data.
 */
public class BudgetRuleViolationException extends NotaireException {

    private final Integer budgetId;
    private final BudgetRule rule;

    public BudgetRuleViolationException(Integer budgetId, BudgetRule rule) {
        super(409, rule.message());
        this.budgetId = budgetId;
        this.rule = rule;
    }

    public Integer getBudgetId() {
        return budgetId;
    }

    public BudgetRule getRule() {
        return rule;
    }
}
