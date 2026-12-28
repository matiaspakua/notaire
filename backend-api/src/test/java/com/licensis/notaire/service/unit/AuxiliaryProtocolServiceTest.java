package com.licensis.notaire.service.unit;

import com.licensis.notaire.adapter.out.persistence.notebook.AuxiliaryProtocolService;
import com.licensis.notaire.application.port.out.folio.FolioCatalogPort;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.adapter.out.persistence.folio.FolioType;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.FolioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuxiliaryProtocolService Unit Tests")
class AuxiliaryProtocolServiceTest {

    @Mock
    private FolioRepository folioRepository;

    @Mock
    private FolioCatalogPort folioCatalog;

    @Mock
    private DeedRepository deedRepository;

    private AuxiliaryProtocolService auxiliaryProtocolService;

    @BeforeEach
    void setUp() {
        auxiliaryProtocolService = new AuxiliaryProtocolService(folioRepository, folioCatalog, deedRepository);
    }

    private Folio availableAuxiliaryFolio() {
        FolioType typeAuxiliary = new FolioType("Protocolo Auxiliar");
        typeAuxiliary.setIsAuxiliary(true);
        Folio folio = new Folio();
        folio.setIdFolio(1);
        folio.setFkIdFolioType(typeAuxiliary);
        return folio;
    }

    @Test
    @DisplayName("Should keep auxiliary numbering independent of the main protocol numbering")
    void shouldKeepAuxiliaryNumberingIndependentFromPrincipal() {
        Folio folio = availableAuxiliaryFolio();
        folio.setYear(2026);
        when(folioRepository.findById(1)).thenReturn(Optional.of(folio));
        when(folioRepository.findMaxNumberDeedByNotaryYearAndType(null, 2026, true, null))
                .thenReturn(Optional.of(5));
        when(deedRepository.save(any(Deed.class))).thenAnswer(inv -> inv.getArgument(0));

        Deed result = auxiliaryProtocolService.startDeed(1, "deed body", LocalDate.now());

        assertThat(result.getNumber()).isEqualTo(6);
    }

    @Test
    @DisplayName("Should start auxiliary numbering at one when no auxiliary deed exists yet")
    void shouldStartAuxiliaryNumberingAtOne() {
        Folio folio = availableAuxiliaryFolio();
        folio.setYear(2026);
        when(folioRepository.findById(1)).thenReturn(Optional.of(folio));
        when(folioRepository.findMaxNumberDeedByNotaryYearAndType(null, 2026, true, null))
                .thenReturn(Optional.empty());
        when(deedRepository.save(any(Deed.class))).thenAnswer(inv -> inv.getArgument(0));

        Deed result = auxiliaryProtocolService.startDeed(1, "deed body", LocalDate.now());

        assertThat(result.getNumber()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should not generate a procedure folder for an auxiliary-protocol deed")
    void shouldNotGenerateFolderForAuxiliaryDeed() {
        Folio folio = availableAuxiliaryFolio();
        when(folioRepository.findById(1)).thenReturn(Optional.of(folio));
        when(folioRepository.findMaxNumberDeedByNotaryYearAndType(null, 0, true, null))
                .thenReturn(Optional.empty());
        when(deedRepository.save(any(Deed.class))).thenAnswer(inv -> inv.getArgument(0));

        Deed result = auxiliaryProtocolService.startDeed(1, "deed body", LocalDate.now());

        assertThat(result.getProcedureList()).isNullOrEmpty();
    }

    @Test
    @DisplayName("Should reject starting a deed on a folio that is not auxiliary")
    void shouldRejectDeedOnNonAuxiliaryFolio() {
        FolioType principal = new FolioType("Protocolo Principal");
        Folio folio = new Folio();
        folio.setIdFolio(2);
        folio.setFkIdFolioType(principal);
        when(folioRepository.findById(2)).thenReturn(Optional.of(folio));

        assertThatThrownBy(() -> auxiliaryProtocolService.startDeed(2, "body", LocalDate.now()))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should reject starting a deed on an auxiliary folio already linked to another deed")
    void shouldRejectDeedOnAlreadyLinkedFolio() {
        Folio folio = availableAuxiliaryFolio();
        folio.setFkIdDeed(new Deed(99));
        when(folioRepository.findById(1)).thenReturn(Optional.of(folio));

        assertThatThrownBy(() -> auxiliaryProtocolService.startDeed(1, "body", LocalDate.now()))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should reject starting a deed when no idFolio is provided")
    void shouldRejectDeedWhenNoFolioIndicated() {
        assertThatThrownBy(() -> auxiliaryProtocolService.startDeed(null, "body", LocalDate.now()))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessage("The auxiliary folio where the deed starts is required");
    }

    @Test
    @DisplayName("Should reject starting a deed when the indicated folio does not exist")
    void shouldRejectDeedWhenFolioNotFound() {
        when(folioRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> auxiliaryProtocolService.startDeed(99, "body", LocalDate.now()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
