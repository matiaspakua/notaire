package com.licensis.notaire.domain.registrationdraft;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Read/write shape of a registration draft for the application. Property names match the JSON
 * document.
 */
public record RegistrationDraftView(
        Integer idRegistrationDraft,
        int number,
        BigDecimal operationPrice,
        String status,
        Date dateGeneration,
        Date dateSubmission,
        String registryEntryNumber,
        Date dateReception,
        String finalRegistrationNumber,
        String registryNotes,
        Date dateCorrection,
        Integer idDeed) {
}
