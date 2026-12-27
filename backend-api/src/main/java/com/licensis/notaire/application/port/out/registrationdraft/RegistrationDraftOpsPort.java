package com.licensis.notaire.application.port.out.registrationdraft;

import java.time.LocalDate;
import java.util.Optional;

import com.licensis.notaire.domain.registrationdraft.RegistrationDraftView;

/**
 * Outbound ops port for registration drafts (issue #1819 / CU82).
 * Returns DTO shapes only so inbound adapters stay free of entities.
 */
public interface RegistrationDraftOpsPort {

    sealed interface DraftResult {
        record Ok(RegistrationDraftView dto) implements DraftResult {}

        record NotFound() implements DraftResult {}

        record Invalid(String message) implements DraftResult {}
    }

    Optional<RegistrationDraftView> findById(Integer id);

    DraftResult generate(Integer idDeed);

    DraftResult submit(Integer id, LocalDate dateSubmission, String registryEntryNumber);

    DraftResult observe(Integer id, String registryNotes, LocalDate dateCorrection);

    DraftResult recordRegistration(Integer id, LocalDate dateReception, String finalRegistrationNumber);
}
