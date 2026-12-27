package com.licensis.notaire.domain.management;

import java.time.LocalDate;

/**
 * Read shape of a management summary for the application. Property names match the JSON document.
 */
public record ManagementSummaryView(
        Integer idManagement,
        int number,
        String heading,
        LocalDate dateStart,
        String currentStatus,
        int procedureCount,
        String notes) {
}
