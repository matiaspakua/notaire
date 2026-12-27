package com.licensis.notaire.dto;

import java.math.BigDecimal;

import java.time.LocalDate;

/**
 * CU10 - Request body for registering the movement data of a single
 * external-entity document (step 5 of the course of events).
 */
public record DtoExternalEntityDocumentMovement(
        Boolean prepared,
        Integer cardNumber,
        LocalDate dateEntry,
        LocalDate dateExit,
        Boolean flagged,
        BigDecimal amountToPay,
        LocalDate datePayment,
        LocalDate dateReleased,
        String notes,
        Boolean delivered) {
}
