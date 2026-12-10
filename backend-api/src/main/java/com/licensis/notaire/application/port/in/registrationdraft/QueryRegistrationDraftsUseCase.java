package com.licensis.notaire.application.port.in.registrationdraft;

import java.util.Optional;

import com.licensis.notaire.domain.registrationdraft.RegistrationDraftView;

/** Query-side inbound port for registration drafts (issue #1819). */
public interface QueryRegistrationDraftsUseCase {

    Optional<RegistrationDraftView> findById(Integer id);
}
