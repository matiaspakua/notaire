package com.licensis.notaire.domain.management;

import java.math.BigDecimal;

/**
 * Read shape of a management financial summary for the application. Property names match the JSON
 * document.
 */
public record ManagementFinancialSummaryView(
        Integer idManagement,
        BigDecimal totalBudgeted,
        BigDecimal totalCollected,
        BigDecimal pendingBalance) {
}
