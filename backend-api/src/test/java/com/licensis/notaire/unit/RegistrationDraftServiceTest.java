package com.licensis.notaire.unit;


import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.business.BusinessConstants;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.adapter.out.persistence.property.Property;
import com.licensis.notaire.business.RegistrationDraft;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.RegistrationDraftRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.adapter.out.persistence.registrationdraft.RegistrationDraftService;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@RequirementCoverage({"CU82"})
@DisplayName("RegistrationDraftService tests")
@ExtendWith(MockitoExtension.class)
class RegistrationDraftServiceTest {

    @Mock
    private RegistrationDraftRepository registrationDraftRepository;

    @Mock
    private DeedRepository deedRepository;

    @Mock
    private ProcedureRepository procedureRepository;

    private RegistrationDraftService registrationDraftService;

    private Deed deed;
    private Property property;
    private Procedure procedure;

    @BeforeEach
    void setUp() {
        registrationDraftService = new RegistrationDraftService(registrationDraftRepository, deedRepository,
                procedureRepository,
                new com.licensis.notaire.application.calendar.OfficeCalendar(java.time.Instant::now));

        deed = new Deed();
        deed.setIdDeed(1);
        deed.setStatus(BusinessConstants.DeedSigned);

        property = new Property();
        property.setIdProperty(1);
        property.setCadastralDesignation("123-456-789");
        property.setFiscalAppraisal(new java.math.BigDecimal("1000"));
        property.setAddress("Fake Street 123");
        property.setRegistrationNumber("M-1");
        property.setVolumeFolioLandRecord("T1-F2-FN3");
        property.setBoundaries("North, South, East, West");

        procedure = new Procedure();
        procedure.setIdProcedure(10);
        procedure.setFkIdProperty(property);
        procedure.setFkIdDeed(deed);
    }

    @Test
    @DisplayName("Should generate a registration draft in status Generada with complete data")
    void shouldGenerateDraftWhenDataIsComplete() {
        when(deedRepository.findById(1)).thenReturn(Optional.of(deed));
        when(procedureRepository.findByFkIdDeedIdDeed(1)).thenReturn(List.of(procedure));
        when(registrationDraftRepository.findTopByOrderByNumberDesc()).thenReturn(Optional.empty());
        when(registrationDraftRepository.save(any(RegistrationDraft.class))).thenAnswer(inv -> inv.getArgument(0));

        RegistrationDraft draft = registrationDraftService.generate(1);

        assertThat(draft.getNumber()).isEqualTo(1);
        assertThat(draft.getStatus()).isEqualTo(BusinessConstants.RegistrationDraftGenerated);
        assertThat(draft.getFkIdDeed()).isEqualTo(deed);
        assertThat(draft.getDateGeneration()).isNotNull();
    }

    @Test
    @DisplayName("Should reject generation when cadastral/registry data is incomplete")
    void shouldRejectGenerationWhenDataIsIncomplete() {
        property.setRegistrationNumber(null);
        when(deedRepository.findById(1)).thenReturn(Optional.of(deed));
        when(procedureRepository.findByFkIdDeedIdDeed(1)).thenReturn(List.of(procedure));

        assertThatThrownBy(() -> registrationDraftService.generate(1))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("registration number");
    }

    @Test
    @DisplayName("Should reject generation when the deed is not signed")
    void shouldRejectGenerationWhenDeedNotSigned() {
        deed.setStatus(BusinessConstants.DeedUnsigned);
        when(deedRepository.findById(1)).thenReturn(Optional.of(deed));

        assertThatThrownBy(() -> registrationDraftService.generate(1))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Firmada");
    }

    @Test
    @DisplayName("Should throw when deed does not exist")
    void shouldThrowWhenDeedNotFound() {
        when(deedRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationDraftService.generate(999))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Deed not found with ID: 999");
    }

    @Test
    @DisplayName("Should register the submission and transition to Presentado")
    void shouldRegisterSubmission() {
        RegistrationDraft draft = buildDraft(1, BusinessConstants.RegistrationDraftGenerated);
        when(registrationDraftRepository.findById(1)).thenReturn(Optional.of(draft));
        when(registrationDraftRepository.save(any(RegistrationDraft.class))).thenAnswer(inv -> inv.getArgument(0));

        RegistrationDraft result = registrationDraftService.submit(1, LocalDate.now(), "ENT-123");

        assertThat(result.getStatus()).isEqualTo(BusinessConstants.RegistrationDraftSubmitted);
        assertThat(result.getRegistryEntryNumber()).isEqualTo("ENT-123");
        assertThat(result.getDateSubmission()).isNotNull();
    }

    @Test
    @DisplayName("Should reject the submission when the registration draft is not in status Generada")
    void shouldRejectSubmissionWhenNotGenerated() {
        RegistrationDraft draft = buildDraft(1, BusinessConstants.RegistrationDraftSubmitted);
        when(registrationDraftRepository.findById(1)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> registrationDraftService.submit(1, LocalDate.now(), "ENT-123"))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should register the observation and transition to Observado")
    void shouldRegisterObservation() {
        RegistrationDraft draft = buildDraft(1, BusinessConstants.RegistrationDraftSubmitted);
        when(registrationDraftRepository.findById(1)).thenReturn(Optional.of(draft));
        when(registrationDraftRepository.save(any(RegistrationDraft.class))).thenAnswer(inv -> inv.getArgument(0));

        RegistrationDraft result = registrationDraftService.observe(1, "Missing survey plan", LocalDate.now());

        assertThat(result.getStatus()).isEqualTo(BusinessConstants.RegistrationDraftObserved);
        assertThat(result.getRegistryNotes()).isEqualTo("Missing survey plan");
        assertThat(result.getDateCorrection()).isNotNull();
    }

    @Test
    @DisplayName("Should reject the observation when the registration draft is not presented")
    void shouldRejectObservationWhenNotSubmitted() {
        RegistrationDraft draft = buildDraft(1, BusinessConstants.RegistrationDraftGenerated);
        when(registrationDraftRepository.findById(1)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> registrationDraftService.observe(1, "Observation", LocalDate.now()))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should register the final registration and transition to Registered")
    void shouldRegisterFinalRegistration() {
        RegistrationDraft draft = buildDraft(1, BusinessConstants.RegistrationDraftSubmitted);
        when(registrationDraftRepository.findById(1)).thenReturn(Optional.of(draft));
        when(registrationDraftRepository.save(any(RegistrationDraft.class))).thenAnswer(inv -> inv.getArgument(0));

        RegistrationDraft result = registrationDraftService.recordRegistration(1, LocalDate.now(), "INS-456");

        assertThat(result.getStatus()).isEqualTo(BusinessConstants.RegistrationDraftRegistered);
        assertThat(result.getFinalRegistrationNumber()).isEqualTo("INS-456");
        assertThat(result.getDateReception()).isNotNull();
    }

    @Test
    @DisplayName("Should reject the final registration when the registration draft is not presented")
    void shouldRejectRegistrationWhenNotSubmitted() {
        RegistrationDraft draft = buildDraft(1, BusinessConstants.RegistrationDraftObserved);
        when(registrationDraftRepository.findById(1)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> registrationDraftService.recordRegistration(1, LocalDate.now(), "INS-456"))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should throw when the registration draft does not exist")
    void shouldThrowWhenDraftNotFound() {
        when(registrationDraftRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> registrationDraftService.submit(999, LocalDate.now(), "ENT-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private RegistrationDraft buildDraft(Integer id, String status) {
        RegistrationDraft draft = new RegistrationDraft();
        draft.setIdRegistrationDraft(id);
        draft.setNumber(1);
        draft.setStatus(status);
        draft.setFkIdDeed(deed);
        return draft;
    }
}
