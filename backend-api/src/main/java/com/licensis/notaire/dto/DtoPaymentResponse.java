package com.licensis.notaire.dto;

import java.math.BigDecimal;

import java.time.LocalDate;

/**
 * API response shape for a payment (Payment), carrying the identifier of its
 * associated budget instead of the JPA entity relation.
 */
public record DtoPaymentResponse(
        Integer idPayment,
        Integer idBudget,
        BigDecimal amount,
        LocalDate date,
        String paymentMethod,
        String notes) {
}
