package com.licensis.notaire.domain.history;

import java.util.Date;

/**
 * Read shape of a history row for the application. Property names match the JSON document.
 * History ports reuse this type so management and history share one view.
 */
public record HistorySummaryView(
        Integer idHistory,
        Date date,
        String notes,
        Integer managementId,
        Integer statusManagementId,
        String statusManagementName) {
}
