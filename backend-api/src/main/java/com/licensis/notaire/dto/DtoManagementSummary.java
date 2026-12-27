package com.licensis.notaire.dto;

import java.time.LocalDate;

/**
 * Read-model for management list/detail endpoints. Avoids serializing the JPA
 * entity, whose lazy collections (procedureList, historyList) and circular
 * back-references cannot be written outside a Hibernate session.
 */
public record DtoManagementSummary(
        Integer idManagement,
        int number,
        String heading,
        LocalDate dateStart,
        String currentStatus,
        int procedureCount,
        String notes) {
}
