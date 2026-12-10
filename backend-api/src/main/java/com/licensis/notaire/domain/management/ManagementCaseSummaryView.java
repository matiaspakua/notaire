package com.licensis.notaire.domain.management;

import java.time.LocalDate;
import java.util.List;

/**
 * Read shape of a management case summary for the application. Nested deeds and documents use the
 * same property names as the JSON document so the web adapter can rebuild the DTO.
 */
public record ManagementCaseSummaryView(
        Integer managementId,
        int managementNumber,
        String heading,
        List<CaseDeedView> deeds,
        List<CaseDocumentView> documents) {

    public record CaseTestimonyView(
            Integer idTestimony,
            int number,
            boolean verified,
            boolean flagged,
            String state,
            int copies) {
    }

    public record CaseDeedView(
            Integer idDeed,
            int number,
            String status,
            List<CaseTestimonyView> testimonies) {
    }

    public record CaseDocumentView(
            Integer idSubmittedDocument,
            String name,
            String typeName,
            Integer idProcedure,
            boolean prepared,
            boolean released,
            boolean observed,
            boolean delivered,
            boolean reentered,
            LocalDate dateDue) {
    }
}
