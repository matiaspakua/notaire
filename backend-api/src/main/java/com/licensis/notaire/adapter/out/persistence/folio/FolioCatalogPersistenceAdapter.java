package com.licensis.notaire.adapter.out.persistence.folio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.folio.FolioCatalogPort;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.domain.folio.Folio;
import com.licensis.notaire.domain.folio.FolioInvalidException;
import com.licensis.notaire.domain.folio.FolioNotFoundException;
import com.licensis.notaire.domain.folio.ProtocolNumberRule;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ProtocolNumberConflictException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.FolioRepository;
import com.licensis.notaire.repository.PersonRepository;

import jakarta.persistence.EntityManager;

/**
 * Maps the legacy {@code business.Folio} entity to the pure domain type for the ports-only controller (issue #1727).
 * Also holds the protocol-number lock and checks behind {@link ProtocolNumberGuard} (issue #2614): this adapter
 * already depends on the folio, deed and person stores, so the guard itself stays off those legacy packages.
 */
@Component
public class FolioCatalogPersistenceAdapter implements FolioCatalogPort {

    static final String FOLIO_NUMBER_CONSTRAINT = "uq_folios_protocol_number";
    static final String DEED_NUMBER_CONSTRAINT = "ex_folios_protocol_deed_number";

    private final FolioRepository folioRepository;
    private final FolioTypeRepository folioTypeRepository;
    private final PersonRepository personRepository;
    private final DeedRepository deedRepository;
    private final EntityManager entityManager;

    public FolioCatalogPersistenceAdapter(
            FolioRepository folioRepository,
            FolioTypeRepository folioTypeRepository,
            PersonRepository personRepository,
            DeedRepository deedRepository,
            EntityManager entityManager) {
        this.folioRepository = folioRepository;
        this.folioTypeRepository = folioTypeRepository;
        this.personRepository = personRepository;
        this.deedRepository = deedRepository;
        this.entityManager = entityManager;
    }

    @Override
    public List<Folio> findAll() {
        return folioRepository.findAll().stream().map(FolioCatalogPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Folio> findByStatus(String status) {
        return folioRepository.findByStatus(status).stream().map(FolioCatalogPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<Folio> findById(int id) {
        return folioRepository.findById(id).map(FolioCatalogPersistenceAdapter::toDomain);
    }

    @Override
    public List<Folio> findAvailableAuxiliaryFolios() {
        return folioRepository.findAvailableAuxiliaryFolios().stream()
                .map(FolioCatalogPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Folio save(Folio folio) {
        prepareFolioWrite(
                folio.id(),
                folio.number(),
                folio.year(),
                folio.folioTypeId(),
                folio.notaryId(),
                folio.deedId());
        com.licensis.notaire.business.Folio entity = folio.id() == null
                ? new com.licensis.notaire.business.Folio()
                : folioRepository.findById(folio.id()).orElseThrow(() -> new FolioNotFoundException(folio.id()));
        applyDomain(entity, folio);
        return toDomain(saveFolio(entity));
    }

    @Override
    public boolean deleteById(int id) {
        Optional<com.licensis.notaire.business.Folio> opt = folioRepository.findById(id);
        if (opt.isEmpty()) {
            return false;
        }
        com.licensis.notaire.business.Folio folio = opt.get();
        prepareFolioDelete(id);
        deleteFolio(folio);
        return true;
    }

    public void lockNotaries(Integer... notaryIds) {
        TreeSet<Integer> ordered = new TreeSet<>();
        if (notaryIds != null) {
            for (Integer id : notaryIds) {
                if (id != null) {
                    ordered.add(id);
                }
            }
        }
        for (Integer id : ordered) {
            personRepository.lockById(id);
        }
    }

    public com.licensis.notaire.business.Folio lockFolio(int folioId) {
        return lockFolio(folioId, null);
    }

    private com.licensis.notaire.business.Folio lockFolio(int folioId, Integer otherNotaryId) {
        com.licensis.notaire.business.Folio preview = folioRepository.findById(folioId)
                .orElseThrow(() -> new ResourceNotFoundException("Folio not found with ID: " + folioId));
        Integer seenNotary = notaryId(preview);
        lockNotaries(seenNotary, otherNotaryId);
        com.licensis.notaire.business.Folio locked = folioRepository.lockById(folioId)
                .orElseThrow(() -> new ResourceNotFoundException("Folio not found with ID: " + folioId));
        entityManager.refresh(locked);
        if (!Objects.equals(seenNotary, notaryId(locked))) {
            throw new OptimisticLockingFailureException("The folio notary changed while it was being written");
        }
        return locked;
    }

    public com.licensis.notaire.business.Folio requireFreeFolio(Integer folioId) {
        if (folioId == null) {
            throw new BusinessValidationException("The folio is required");
        }
        com.licensis.notaire.business.Folio folio = lockFolio(folioId);
        if (folio.getFkIdDeed() != null || isUsedStatus(folio.getStatus())) {
            refuse(ProtocolNumberRule.FOLIO_TAKEN, folio.getNumber(), folio);
        }
        return folio;
    }

    public void prepareDeedCreate(int deedNumber, Integer folioId) {
        com.licensis.notaire.business.Folio folio = requireFreeFolio(folioId);
        refuseIfDeedNumberTaken(deedNumber, folio, null);
    }

    public void prepareDeedEdit(Integer deedId, int deedNumber) {
        if (deedId == null) {
            return;
        }
        List<com.licensis.notaire.business.Folio> linked = folioRepository.findAllByFkIdDeedIdDeed(deedId);
        if (linked.size() > 1) {
            throw new BusinessValidationException("A deed with several folios cannot be edited");
        }
        if (!linked.isEmpty()) {
            com.licensis.notaire.business.Folio locked = lockFolio(linked.get(0).getIdFolio());
            refuseIfDeedNumberTaken(deedNumber, locked, deedId);
        }
    }

    public void linkDeedToFolio(Integer deedId, Integer folioId) {
        if (folioId == null || deedId == null) {
            return;
        }
        Deed deed = deedRepository.findById(deedId)
                .orElseThrow(() -> new BusinessValidationException("Deed not found: " + deedId));
        com.licensis.notaire.business.Folio folio;
        try {
            folio = lockFolio(folioId);
        } catch (ResourceNotFoundException missing) {
            throw new BusinessValidationException("Folio not found: " + folioId);
        }
        if (folio.getFkIdDeed() != null && !folio.getFkIdDeed().getIdDeed().equals(deed.getIdDeed())) {
            refuse(ProtocolNumberRule.FOLIO_TAKEN, folio.getNumber(), folio);
        }
        folio.setFkIdDeed(deed);
        saveFolio(folio);
    }

    public void prepareFolioWrite(
            Integer folioId, int number, int year, Integer typeId, Integer notaryId, Integer deedId) {
        com.licensis.notaire.business.Folio existing = null;
        if (folioId != null) {
            existing = lockFolio(folioId, notaryId);
            if (existing.getFkIdDeed() != null
                    && (deedId == null || !existing.getFkIdDeed().getIdDeed().equals(deedId))) {
                refuse(ProtocolNumberRule.FOLIO_IN_USE, existing.getNumber(), existing);
            }
        } else {
            lockNotaries(notaryId);
        }
        FolioType type = typeId == null ? null : folioTypeRepository.findById(typeId).orElse(null);
        boolean auxiliary = type != null && type.isIsAuxiliary();
        if (notaryId != null && folioNumberTaken(number, year, notaryId, auxiliary, folioId)) {
            throw new ProtocolNumberConflictException(
                    ProtocolNumberRule.FOLIO_NUMBER_TAKEN, number, notaryId, year, auxiliary);
        }
        if (deedId != null && notaryId != null) {
            Deed deed = deedRepository.findById(deedId).orElse(null);
            if (deed != null && folioRepository.existsNumberDeedByNotaryYearAndType(
                    deed.getNumber(), notaryId, year, auxiliary, deedId)) {
                throw new ProtocolNumberConflictException(
                        ProtocolNumberRule.DEED_NUMBER_TAKEN, deed.getNumber(), notaryId, year, auxiliary);
            }
        }
        if (existing != null && deedId != null && existing.getFkIdDeed() == null && isUsedStatus(existing.getStatus())) {
            refuse(ProtocolNumberRule.FOLIO_TAKEN, existing.getNumber(), existing);
        }
    }

    public void prepareFolioDelete(int folioId) {
        com.licensis.notaire.business.Folio folio = lockFolio(folioId);
        if (folio.getFkIdDeed() != null || isUsedStatus(folio.getStatus())) {
            refuse(ProtocolNumberRule.FOLIO_IN_USE, folio.getNumber(), folio);
        }
    }

    public void prepareTypeProtocolChange(int typeId, boolean auxiliary) {
        List<com.licensis.notaire.business.Folio> owned = folioRepository.findByFkIdFolioTypeIdFolioType(typeId);
        List<Integer> notaries = new ArrayList<>();
        for (com.licensis.notaire.business.Folio folio : owned) {
            notaries.add(notaryId(folio));
        }
        lockNotaries(notaries.toArray(Integer[]::new));
        for (com.licensis.notaire.business.Folio folio : owned) {
            Integer notary = notaryId(folio);
            if (notary == null) {
                continue;
            }
            if (folioNumberTaken(folio.getNumber(), folio.getYear(), notary, auxiliary, folio.getIdFolio())) {
                throw new ProtocolNumberConflictException(
                        ProtocolNumberRule.FOLIO_NUMBER_TAKEN,
                        folio.getNumber(),
                        notary,
                        folio.getYear(),
                        auxiliary);
            }
            if (folio.getFkIdDeed() != null
                    && folioRepository.existsNumberDeedByNotaryYearAndType(
                            folio.getFkIdDeed().getNumber(),
                            notary,
                            folio.getYear(),
                            auxiliary,
                            folio.getFkIdDeed().getIdDeed())) {
                throw new ProtocolNumberConflictException(
                        ProtocolNumberRule.DEED_NUMBER_TAKEN,
                        folio.getFkIdDeed().getNumber(),
                        notary,
                        folio.getYear(),
                        auxiliary);
            }
        }
    }

    public int nextAuxiliaryNumber(int folioId) {
        com.licensis.notaire.business.Folio folio = folioRepository.findById(folioId)
                .orElseThrow(() -> new ResourceNotFoundException("Folio not found with ID: " + folioId));
        Integer notary = notaryId(folio);
        boolean auxiliary = folio.getFkIdFolioType() != null && folio.getFkIdFolioType().isIsAuxiliary();
        return folioRepository.findMaxNumberDeedByNotaryYearAndType(notary, folio.getYear(), auxiliary, null).orElse(0)
                + 1;
    }

    public com.licensis.notaire.business.Folio saveFolio(com.licensis.notaire.business.Folio folio) {
        try {
            com.licensis.notaire.business.Folio saved = folioRepository.save(folio);
            folioRepository.flush();
            return saved;
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, folio);
        }
    }

    public void deleteFolio(com.licensis.notaire.business.Folio folio) {
        try {
            folioRepository.delete(folio);
            folioRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, folio);
        }
    }

    public RuntimeException translate(
            DataIntegrityViolationException ex, com.licensis.notaire.business.Folio folio) {
        return translate(ex, folio, null);
    }

    /**
     * Names a protocol-number refusal from the folio being written. Nothing is
     * read after the failure: a new folio has no stored row, and PostgreSQL has
     * already aborted the transaction (issue #2614, scenario 18).
     */
    public RuntimeException translate(
            DataIntegrityViolationException ex,
            com.licensis.notaire.business.Folio folio,
            Integer deedNumberBeingWritten) {
        Integer number = deedNumberBeingWritten;
        if (number == null && folio != null && folio.getFkIdDeed() != null) {
            number = folio.getFkIdDeed().getNumber();
        }
        Boolean auxiliary = folio == null || folio.getFkIdFolioType() == null
                ? null
                : folio.getFkIdFolioType().isIsAuxiliary();
        return translate(
                ex,
                folio == null ? null : folio.getNumber(),
                folio == null ? null : notaryId(folio),
                folio == null ? null : folio.getYear(),
                auxiliary,
                number);
    }

    /**
     * Same refusal, from the numbering fields already read. The guard stays off
     * the legacy folio type (R8, issue #2614).
     */
    public RuntimeException translate(
            DataIntegrityViolationException ex,
            Integer folioNumber,
            Integer notaryId,
            Integer year,
            Boolean auxiliary,
            Integer deedNumberBeingWritten) {
        String constraint = constraintName(ex);
        boolean folioNumberTaken = FOLIO_NUMBER_CONSTRAINT.equals(constraint);
        boolean deedNumberTaken = DEED_NUMBER_CONSTRAINT.equals(constraint);
        if (!folioNumberTaken && !deedNumberTaken) {
            return ex;
        }
        if (folioNumberTaken) {
            return conflict(ProtocolNumberRule.FOLIO_NUMBER_TAKEN, folioNumber, notaryId, year, auxiliary);
        }
        return conflict(
                ProtocolNumberRule.DEED_NUMBER_TAKEN, deedNumberBeingWritten, notaryId, year, auxiliary);
    }

    public void refuseIfDeedNumberTaken(int number, com.licensis.notaire.business.Folio folio, Integer excludedDeedId) {
        Integer notary = notaryId(folio);
        if (notary == null || folio.getFkIdFolioType() == null) {
            return;
        }
        boolean auxiliary = folio.getFkIdFolioType().isIsAuxiliary();
        if (folioRepository.existsNumberDeedByNotaryYearAndType(
                number, notary, folio.getYear(), auxiliary, excludedDeedId)) {
            throw new ProtocolNumberConflictException(
                    ProtocolNumberRule.DEED_NUMBER_TAKEN, number, notary, folio.getYear(), auxiliary);
        }
    }

    private boolean folioNumberTaken(int number, int year, int notaryId, boolean auxiliary, Integer excludedFolioId) {
        return folioRepository.existsNumberByNotaryYearAndType(number, notaryId, year, auxiliary, excludedFolioId);
    }

    private void refuse(ProtocolNumberRule rule, Integer number, com.licensis.notaire.business.Folio folio) {
        throw conflict(rule, number, folio);
    }

    private ProtocolNumberConflictException conflict(
            ProtocolNumberRule rule, Integer number, com.licensis.notaire.business.Folio folio) {
        Boolean auxiliary = folio == null || folio.getFkIdFolioType() == null
                ? null
                : folio.getFkIdFolioType().isIsAuxiliary();
        return conflict(
                rule,
                number,
                folio == null ? null : notaryId(folio),
                folio == null ? null : folio.getYear(),
                auxiliary);
    }

    private ProtocolNumberConflictException conflict(
            ProtocolNumberRule rule,
            Integer number,
            Integer notaryId,
            Integer year,
            Boolean auxiliary) {
        if (auxiliary == null) {
            return new ProtocolNumberConflictException(rule, number, notaryId, year, (String) null);
        }
        return new ProtocolNumberConflictException(rule, number, notaryId, year, auxiliary);
    }

    private static boolean isUsedStatus(String status) {
        return "Utilizado".equals(status);
    }

    private static Integer notaryId(com.licensis.notaire.business.Folio folio) {
        return folio.getFkIdNotaryPerson() == null ? null : folio.getFkIdNotaryPerson().getPersonId();
    }

    static String constraintName(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof PSQLException psql) {
                ServerErrorMessage message = psql.getServerErrorMessage();
                if (message != null && message.getConstraint() != null) {
                    return message.getConstraint();
                }
            }
            current = current.getCause();
        }
        return null;
    }

    private void applyDomain(com.licensis.notaire.business.Folio entity, Folio folio) {
        entity.setNumber(folio.number());
        entity.setYear(folio.year());
        entity.setStatus(folio.status());
        entity.setNotes(folio.notes());
        if (folio.folioTypeId() != null) {
            FolioType type = folioTypeRepository
                    .findById(folio.folioTypeId())
                    .orElseThrow(() -> new FolioInvalidException("Folio type not found: " + folio.folioTypeId()));
            entity.setFkIdFolioType(type);
        }
        if (folio.notaryId() != null) {
            Person notary = personRepository
                    .findById(folio.notaryId())
                    .orElseThrow(() -> new FolioInvalidException("Notary not found: " + folio.notaryId()));
            entity.setFkIdNotaryPerson(notary);
        }
        if (folio.deedId() != null) {
            Deed deed = deedRepository
                    .findById(folio.deedId())
                    .orElseThrow(() -> new FolioInvalidException("Deed not found: " + folio.deedId()));
            entity.setFkIdDeed(deed);
        }
    }

    private static Folio toDomain(com.licensis.notaire.business.Folio entity) {
        FolioType type = entity.getFkIdFolioType();
        Person notary = entity.getFkIdNotaryPerson();
        Deed deed = entity.getFkIdDeed();
        return Folio.restore(
                entity.getIdFolio(),
                entity.getNumber(),
                entity.getYear(),
                entity.getStatus(),
                entity.getNotes(),
                type == null ? null : type.getIdFolioType(),
                type == null ? null : type.getName(),
                type == null ? null : type.getNotes(),
                type != null && Boolean.TRUE.equals(type.getEnabled()),
                type != null && type.isIsAuxiliary(),
                notary == null ? null : notary.getPersonId(),
                notary == null ? null : notary.getFirstName(),
                notary == null ? null : notary.getLastName(),
                notary == null ? null : notary.getIdentificationNumber(),
                notary == null ? null : notary.getNotaryRegistrationNumber(),
                deed == null ? null : deed.getIdDeed(),
                deed == null ? null : Integer.valueOf(deed.getNumber()),
                deed == null ? null : deed.getStatus(),
                entity.getVersion());
    }
}
