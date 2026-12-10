package com.licensis.notaire.domain.concept;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Read/write shape of a concept for the application. Property names match the JSON document.
 * Nested budget templates stay maps so the web adapter can rebuild {@code DtoConcept}.
 */
public record ConceptView(
        Integer idConcept,
        String name,
        BigDecimal value,
        Integer percentage,
        Integer version,
        Boolean enabled,
        Boolean fixed,
        List<Map<String, Object>> budgetTemplates) {
}
