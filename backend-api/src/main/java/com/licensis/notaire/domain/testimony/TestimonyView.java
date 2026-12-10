package com.licensis.notaire.domain.testimony;

import java.util.List;
import java.util.Map;

/**
 * Read/write shape of a testimony for the application (CU). Nested documents stay maps so the
 * web adapter can rebuild {@code DtoTestimony} without the domain depending on that type.
 * Property names match the JSON document.
 */
public record TestimonyView(
        Integer idTestimony,
        Map<String, Object> deed,
        int number,
        boolean flagged,
        boolean verified,
        String notes,
        int version,
        List<Map<String, Object>> copies,
        List<Map<String, Object>> testimonyMovements) {
}
