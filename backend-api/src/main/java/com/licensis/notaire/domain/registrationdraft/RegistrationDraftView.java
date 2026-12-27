package com.licensis.notaire.domain.registrationdraft;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Read/write shape of a registration draft for the application. Property names match the JSON
 * document.
 */
public record RegistrationDraftView(
        Integer idRegistrationDraft,
        int number,
        BigDecimal operationPrice,
        String status,
        LocalDate dateGeneration,
        LocalDate dateSubmission,
        String registryEntryNumber,
        LocalDate dateReception,
        String finalRegistrationNumber,
        String registryNotes,
        LocalDate dateCorrection,
        Integer idDeed) {
}
