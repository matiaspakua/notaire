package com.licensis.notaire.unit.folio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.folio.FolioCatalogPersistenceAdapter;
import com.licensis.notaire.adapter.out.persistence.folio.FolioType;
import com.licensis.notaire.adapter.out.persistence.folio.FolioTypeRepository;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.domain.folio.ProtocolNumberRule;
import com.licensis.notaire.exception.ProtocolNumberConflictException;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.FolioRepository;
import com.licensis.notaire.repository.PersonRepository;

import jakarta.persistence.EntityManager;

/**
 * A named constraint is translated from the folio being written. A new folio
 * has no stored row, so a lookup by id names 0. Issue #2614, scenario 18.
 */
@DisplayName("Protocol number translation (#2614)")
class ProtocolNumberTranslationTest {

    private final FolioRepository folios = mock(FolioRepository.class);
    private final FolioTypeRepository types = mock(FolioTypeRepository.class);
    private final PersonRepository people = mock(PersonRepository.class);
    private final DeedRepository deeds = mock(DeedRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final FolioCatalogPersistenceAdapter adapter = new FolioCatalogPersistenceAdapter(
            folios, types, people, deeds, entityManager);

    private FolioType principal;
    private Person notary;

    @BeforeEach
    void setUp() {
        principal = new FolioType(3, "Principal");
        principal.setIsAuxiliary(false);
        notary = new Person();
        notary.setPersonId(31);
    }

    @Test
    @DisplayName("aNewFolioRefusedByTheConstraintNamesTheNumberNotaryAndYearBeingWritten")
    void aNewFolioRefusedByTheConstraintNamesTheNumberNotaryAndYearBeingWritten() {
        Folio written = folio(null, 17, 2026);
        when(folios.save(any(Folio.class))).thenThrow(constraint("uq_folios_protocol_number"));

        assertThatThrownBy(() -> adapter.saveFolio(written))
                .isInstanceOf(ProtocolNumberConflictException.class)
                .satisfies(error -> {
                    ProtocolNumberConflictException refused = (ProtocolNumberConflictException) error;
                    assertThat(refused.getRule()).isEqualTo(ProtocolNumberRule.FOLIO_NUMBER_TAKEN);
                    assertThat(refused.getNumber()).as("number of the folio being written").isEqualTo(17);
                    assertThat(refused.getNotaryId()).isEqualTo(31);
                    assertThat(refused.getYear()).isEqualTo(2026);
                    assertThat(refused.getNumber()).isNotEqualTo(0);
                    assertThat(refused.getNotaryId()).isNotEqualTo(0);
                    assertThat(refused.getYear()).isNotEqualTo(0);
                });
        verify(folios, never()).findById(any());
    }

    @Test
    @DisplayName("anEditedFolioRefusedByTheConstraintNamesTheNumberBeingWrittenAndDoesNotQuery")
    void anEditedFolioRefusedByTheConstraintNamesTheNumberBeingWrittenAndDoesNotQuery() {
        Folio stored = folio(5, 4, 2025);
        Folio written = folio(5, 17, 2026);
        when(folios.findById(5)).thenReturn(Optional.of(stored));
        when(folios.save(any(Folio.class))).thenThrow(constraint("uq_folios_protocol_number"));

        assertThatThrownBy(() -> adapter.saveFolio(written))
                .isInstanceOf(ProtocolNumberConflictException.class)
                .satisfies(error -> {
                    ProtocolNumberConflictException refused = (ProtocolNumberConflictException) error;
                    assertThat(refused.getRule()).isEqualTo(ProtocolNumberRule.FOLIO_NUMBER_TAKEN);
                    assertThat(refused.getNumber()).as("number being written, not the stored one").isEqualTo(17);
                    assertThat(refused.getNotaryId()).isEqualTo(31);
                    assertThat(refused.getYear()).isEqualTo(2026);
                });
        verify(folios, never()).findById(any());
    }

    @Test
    @DisplayName("aDeedNumberConstraintNamesTheDeedNumberBeingWritten")
    void aDeedNumberConstraintNamesTheDeedNumberBeingWritten() {
        Folio written = folio(null, 8, 2026);
        Deed deed = new Deed();
        deed.setIdDeed(12);
        deed.setNumber(44);
        written.setFkIdDeed(deed);
        when(folios.save(any(Folio.class))).thenThrow(constraint("ex_folios_protocol_deed_number"));

        assertThatThrownBy(() -> adapter.saveFolio(written))
                .isInstanceOf(ProtocolNumberConflictException.class)
                .satisfies(error -> {
                    ProtocolNumberConflictException refused = (ProtocolNumberConflictException) error;
                    assertThat(refused.getRule()).isEqualTo(ProtocolNumberRule.DEED_NUMBER_TAKEN);
                    assertThat(refused.getNumber()).isEqualTo(44);
                    assertThat(refused.getNotaryId()).isEqualTo(31);
                    assertThat(refused.getYear()).isEqualTo(2026);
                });
        verify(folios, never()).findById(any());
    }

    @Test
    @DisplayName("anyOtherDatabaseErrorComesBackAsItWas")
    void anyOtherDatabaseErrorComesBackAsItWas() {
        Folio written = folio(null, 17, 2026);
        DataIntegrityViolationException other = new DataIntegrityViolationException(
                "fk", new SQLException("fk", "23503"));
        when(folios.save(any(Folio.class))).thenThrow(other);

        assertThatThrownBy(() -> adapter.saveFolio(written)).isSameAs(other);
    }

    private Folio folio(Integer id, int number, int year) {
        Folio folio = new Folio();
        folio.setIdFolio(id);
        folio.setNumber(number);
        folio.setYear(year);
        folio.setStatus("Nuevo");
        folio.setFkIdFolioType(principal);
        folio.setFkIdNotaryPerson(notary);
        return folio;
    }

    private static DataIntegrityViolationException constraint(String name) {
        String raw = "SERROR\0C23505\0Mduplicate key\0n" + name + "\0";
        return new DataIntegrityViolationException("constraint", new PSQLException(new ServerErrorMessage(raw)));
    }
}
