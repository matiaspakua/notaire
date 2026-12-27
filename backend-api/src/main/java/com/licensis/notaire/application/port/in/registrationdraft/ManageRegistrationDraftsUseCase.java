package com.licensis.notaire.application.port.in.registrationdraft;

import java.time.LocalDate;

import com.licensis.notaire.application.port.out.registrationdraft.RegistrationDraftOpsPort.DraftResult;

/** Write-side inbound port for registration drafts (issue #1819 / CU82). */
public interface ManageRegistrationDraftsUseCase {

    DraftResult generate(Integer idDeed);

    DraftResult submit(Integer id, LocalDate dateSubmission, String registryEntryNumber);

    DraftResult observe(Integer id, String registryNotes, LocalDate dateCorrection);

    DraftResult recordRegistration(Integer id, LocalDate dateReception, String finalRegistrationNumber);
}
