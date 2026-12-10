package com.licensis.notaire.domain.procedure;

import java.util.List;
import java.util.Map;

/**
 * Read/write shape of a procedure type for the application. Nested templates stay maps so the
 * web adapter can rebuild {@code DtoProcedureType} without the domain depending on that type.
 * Property names match the JSON document.
 */
public record ProcedureTypeView(
        Integer idProcedureType,
        String name,
        Boolean isArchived,
        Boolean isRegistered,
        Boolean associatesProperties,
        String notes,
        Boolean enabled,
        Integer version,
        List<Map<String, Object>> templateProcedures,
        Integer workflowDefinitionId,
        String workflowDefinitionName) {

    public ProcedureTypeView {
        templateProcedures = templateProcedures == null ? List.of() : List.copyOf(templateProcedures);
    }
}
