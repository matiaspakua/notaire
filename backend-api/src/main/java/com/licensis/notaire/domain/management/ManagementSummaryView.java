package com.licensis.notaire.domain.management;

import java.util.Date;

/**
 * Read shape of a management summary for the application. Property names match the JSON document.
 */
public record ManagementSummaryView(
        Integer idManagement,
        int number,
        String heading,
        Date dateStart,
        String currentStatus,
        int procedureCount,
        String notes) {
}
