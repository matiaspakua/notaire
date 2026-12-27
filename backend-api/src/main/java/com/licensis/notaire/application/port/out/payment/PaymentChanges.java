package com.licensis.notaire.application.port.out.payment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Partial write model handed to
 * {@link PaymentRepositoryPort#applyChanges(Integer, PaymentChanges)}: a {@code null}
 * field means "leave the stored value untouched".
 *
 * @param amount        new amount, already validated when present
 * @param date          new date, or {@code null} to leave unchanged
 * @param notes         new observations, or {@code null} to leave unchanged
 * @param paymentMethod new payment method, or {@code null} to leave unchanged
 */
public record PaymentChanges(BigDecimal amount, LocalDate date, String notes, String paymentMethod) {

    public PaymentChanges {
        date = date;
    }

    @Override
    public LocalDate date() {
        return date;
    }
}
