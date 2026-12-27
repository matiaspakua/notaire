package com.licensis.notaire.dto;

import java.time.LocalDate;

/**
 * Read-model for history endpoints. A POJO record without dependencies
 * on backend entity classes; mapping from `History` is performed in the
 * `backend-api` module where the entity type is available.
 */
public record DtoHistorySummary(
        Integer idHistory,
        LocalDate date,
        String notes,
        Integer managementId,
        Integer statusManagementId,
        String statusManagementName) {
}
