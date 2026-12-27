package com.licensis.notaire.adapter.out.persistence.registrationdraft;

import java.time.LocalDate;
import java.util.Optional;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.registrationdraft.RegistrationDraftOpsPort;
import com.licensis.notaire.domain.registrationdraft.RegistrationDraftView;
import com.licensis.notaire.dto.DtoRegistrationDraft;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ResourceNotFoundException;

/**
 * Ops adapter for registration drafts. Wraps {@link RegistrationDraftService} and maps
 * entities/exceptions to DTO sealed results for the inbound ports (issue #1819).
 */
@Component
public class RegistrationDraftOpsAdapter implements RegistrationDraftOpsPort {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    static RegistrationDraftView toView(DtoRegistrationDraft dto) {
        return JSON.convertValue(dto, RegistrationDraftView.class);
    }

    private final RegistrationDraftService service;

    public RegistrationDraftOpsAdapter(RegistrationDraftService service) {
        this.service = service;
    }

    @Override
    public Optional<RegistrationDraftView> findById(Integer id) {
        return service.findById(id).map(RegistrationDraftLegacyMapper::toDto).map(RegistrationDraftOpsAdapter::toView);
    }

    @Override
    public DraftResult generate(Integer idDeed) {
        try {
            return new DraftResult.Ok(toView(RegistrationDraftLegacyMapper.toDto(service.generate(idDeed))));
        } catch (ResourceNotFoundException e) {
            return new DraftResult.NotFound();
        } catch (BusinessValidationException e) {
            return new DraftResult.Invalid(e.getMessage());
        }
    }

    @Override
    public DraftResult submit(Integer id, LocalDate dateSubmission, String registryEntryNumber) {
        try {
            return new DraftResult.Ok(toView(
                    RegistrationDraftLegacyMapper.toDto(service.submit(id, dateSubmission, registryEntryNumber))));
        } catch (ResourceNotFoundException e) {
            return new DraftResult.NotFound();
        } catch (BusinessValidationException e) {
            return new DraftResult.Invalid(e.getMessage());
        }
    }

    @Override
    public DraftResult observe(Integer id, String registryNotes, LocalDate dateCorrection) {
        try {
            return new DraftResult.Ok(toView(
                    RegistrationDraftLegacyMapper.toDto(service.observe(id, registryNotes, dateCorrection))));
        } catch (ResourceNotFoundException e) {
            return new DraftResult.NotFound();
        } catch (BusinessValidationException e) {
            return new DraftResult.Invalid(e.getMessage());
        }
    }

    @Override
    public DraftResult recordRegistration(Integer id, LocalDate dateReception, String finalRegistrationNumber) {
        try {
            return new DraftResult.Ok(toView(RegistrationDraftLegacyMapper.toDto(
                    service.recordRegistration(id, dateReception, finalRegistrationNumber))));
        } catch (ResourceNotFoundException e) {
            return new DraftResult.NotFound();
        } catch (BusinessValidationException e) {
            return new DraftResult.Invalid(e.getMessage());
        }
    }
}
