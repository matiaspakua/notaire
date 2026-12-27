package com.licensis.notaire.application.port.in.payment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Input of {@link EditPaymentUseCase}. Every field except {@code paymentId} is optional:
 * a {@code null} means "leave unchanged".
 *
 * @param paymentId     payment to edit
 * @param amount        new amount; must be positive when present
 * @param date          new date, or {@code null} to leave unchanged
 * @param notes         new observations, or {@code null} to leave unchanged
 * @param paymentMethod new payment method, or {@code null} to leave unchanged
 */
public record EditPaymentCommand(
        Integer paymentId,
        BigDecimal amount,
        LocalDate date,
        String notes,
        String paymentMethod) {

    public EditPaymentCommand {
        date = date;
    }

    @Override
    public LocalDate date() {
        return date;
    }
}
