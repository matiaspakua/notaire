package com.licensis.notaire.domain.testimony;

import java.time.LocalDate;
import java.util.Map;

/**
 * Read/write shape of a testimony movement. {@code testimony} is the nested document
 * (often only {@code idTestimony}) so the JSON round-trip keeps that object.
 */
public record TestimonyMovementView(
        Integer idTestimonyMovement,
        Map<String, Object> testimony,
        LocalDate dateEntry,
        LocalDate dateExit,
        LocalDate dateRegistration,
        boolean registered,
        int cardNumber,
        String notes,
        boolean observedByRegistry,
        int version) {
}
