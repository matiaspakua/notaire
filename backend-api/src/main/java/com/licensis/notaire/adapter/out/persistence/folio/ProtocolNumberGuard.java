package com.licensis.notaire.adapter.out.persistence.folio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.folio.ProtocolNumberGuardPort;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.domain.folio.ProtocolNumberRule;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ProtocolNumberConflictException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.FolioRepository;
import com.licensis.notaire.repository.PersonRepository;

import jakarta.persistence.EntityManager;

/**
 * One lock order for every protocol-number write: notaries ascending, then the
 * folio (issue #2614, ADR-041). A named constraint becomes the same refusal.
 */
@Component
public class ProtocolNumberGuard implements ProtocolNumberGuardPort {

    static final String FOLIO_NUMBER_CONSTRAINT = "uq_folios_protocol_number";
    static final String DEED_NUMBER_CONSTRAINT = "ex_folios_protocol_deed_number";

    private final FolioRepository folios;
    private final PersonRepository people;
    private final DeedRepository deeds;
    private final FolioTypeRepository types;
    private final EntityManager entityManager;

    public ProtocolNumberGuard(
            FolioRepository folios,
            PersonRepository people,
            DeedRepository deeds,
            FolioTypeRepository types,
            EntityManager entityManager) {
        this.folios = folios;
        this.people = people;
        this.deeds = deeds;
        this.types = types;
        this.entityManager = entityManager;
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
            people.lockById(id);
        }
    }

    public Folio lockFolio(int folioId) {
        Folio preview = folios.findById(folioId)
                .orElseThrow(() -> new ResourceNotFoundException("Folio not found with ID: " + folioId));
        Integer seenNotary = notaryId(preview);
        lockNotaries(seenNotary);
        Folio locked = folios.lockById(folioId)
                .orElseThrow(() -> new ResourceNotFoundException("Folio not found with ID: " + folioId));
        entityManager.refresh(locked);
        if (!Objects.equals(seenNotary, notaryId(locked))) {
            throw new OptimisticLockingFailureException("The folio notary changed while it was being written");
        }
        return locked;
    }

    public Folio requireFreeFolio(Integer folioId) {
        if (folioId == null) {
            throw new BusinessValidationException("The folio is required");
        }
        Folio folio = lockFolio(folioId);
        if (folio.getFkIdDeed() != null || isUsedStatus(folio.getStatus())) {
            refuse(ProtocolNumberRule.FOLIO_TAKEN, folio.getNumber(), folio);
        }
        return folio;
    }

    public void prepareDeedCreate(int deedNumber, Integer folioId) {
        Folio folio = requireFreeFolio(folioId);
        refuseIfDeedNumberTaken(deedNumber, folio, null);
    }

    public void prepareDeedEdit(Deed deed) {
        if (deed.getIdDeed() == null) {
            return;
        }
        List<Folio> linked = folios.findAllByFkIdDeedIdDeed(deed.getIdDeed());
        if (linked.size() > 1) {
            throw new BusinessValidationException("A deed with several folios cannot be edited");
        }
        if (!linked.isEmpty()) {
            Folio locked = lockFolio(linked.get(0).getIdFolio());
            refuseIfDeedNumberTaken(deed.getNumber(), locked, deed.getIdDeed());
        }
    }

    public void linkDeedToFolio(Deed deed, Integer folioId) {
        if (folioId == null) {
            return;
        }
        Folio folio;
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

    @Override
    public void prepareFolioWrite(
            Integer folioId, int number, int year, Integer typeId, Integer notaryId, Integer deedId) {
        Integer previousNotary = null;
        Folio existing = null;
        if (folioId != null) {
            existing = lockFolio(folioId);
            previousNotary = notaryId(existing);
            if (existing.getFkIdDeed() != null
                    && (deedId == null || !existing.getFkIdDeed().getIdDeed().equals(deedId))) {
                refuse(ProtocolNumberRule.FOLIO_IN_USE, existing.getNumber(), existing);
            }
        }
        lockNotaries(previousNotary, notaryId);
        FolioType type = typeId == null ? null : types.findById(typeId).orElse(null);
        boolean auxiliary = type != null && type.isIsAuxiliary();
        if (notaryId != null && folioNumberTaken(number, year, notaryId, auxiliary, folioId)) {
            throw new ProtocolNumberConflictException(
                    ProtocolNumberRule.FOLIO_NUMBER_TAKEN, number, notaryId, year, auxiliary);
        }
        if (deedId != null && notaryId != null) {
            Deed deed = deeds.findById(deedId).orElse(null);
            if (deed != null && folios.existsNumberDeedByNotaryYearAndType(
                    deed.getNumber(), notaryId, year, auxiliary, deedId)) {
                throw new ProtocolNumberConflictException(
                        ProtocolNumberRule.DEED_NUMBER_TAKEN, deed.getNumber(), notaryId, year, auxiliary);
            }
        }
        if (existing != null && deedId != null && existing.getFkIdDeed() == null && isUsedStatus(existing.getStatus())) {
            refuse(ProtocolNumberRule.FOLIO_TAKEN, existing.getNumber(), existing);
        }
    }

    @Override
    public void prepareFolioDelete(int folioId) {
        Folio folio = lockFolio(folioId);
        if (folio.getFkIdDeed() != null || isUsedStatus(folio.getStatus())) {
            refuse(ProtocolNumberRule.FOLIO_IN_USE, folio.getNumber(), folio);
        }
    }

    public void prepareTypeProtocolChange(int typeId, boolean auxiliary) {
        List<Folio> owned = folios.findByFkIdFolioTypeIdFolioType(typeId);
        List<Integer> notaries = new ArrayList<>();
        for (Folio folio : owned) {
            notaries.add(notaryId(folio));
        }
        lockNotaries(notaries.toArray(Integer[]::new));
        for (Folio folio : owned) {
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
                    && folios.existsNumberDeedByNotaryYearAndType(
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

    public int nextAuxiliaryNumber(Folio folio) {
        Integer notary = notaryId(folio);
        boolean auxiliary = folio.getFkIdFolioType() != null && folio.getFkIdFolioType().isIsAuxiliary();
        return folios.findMaxNumberDeedByNotaryYearAndType(notary, folio.getYear(), auxiliary, null).orElse(0) + 1;
    }

    public Folio saveFolio(Folio folio) {
        try {
            Folio saved = folios.save(folio);
            folios.flush();
            return saved;
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, folio);
        }
    }

    public void deleteFolio(Folio folio) {
        try {
            folios.delete(folio);
            folios.flush();
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, folio);
        }
    }

    public RuntimeException translate(DataIntegrityViolationException ex, Folio folio) {
        String constraint = constraintName(ex);
        if (FOLIO_NUMBER_CONSTRAINT.equals(constraint)) {
            return conflict(ProtocolNumberRule.FOLIO_NUMBER_TAKEN, folio == null ? null : folio.getNumber(), folio);
        }
        if (DEED_NUMBER_CONSTRAINT.equals(constraint)) {
            Integer number = folio != null && folio.getFkIdDeed() != null ? folio.getFkIdDeed().getNumber() : null;
            return conflict(ProtocolNumberRule.DEED_NUMBER_TAKEN, number, folio);
        }
        return ex;
    }

    public void refuseIfDeedNumberTaken(int number, Folio folio, Integer excludedDeedId) {
        Integer notary = notaryId(folio);
        if (notary == null || folio.getFkIdFolioType() == null) {
            return;
        }
        boolean auxiliary = folio.getFkIdFolioType().isIsAuxiliary();
        if (folios.existsNumberDeedByNotaryYearAndType(number, notary, folio.getYear(), auxiliary, excludedDeedId)) {
            throw new ProtocolNumberConflictException(
                    ProtocolNumberRule.DEED_NUMBER_TAKEN, number, notary, folio.getYear(), auxiliary);
        }
    }

    private boolean folioNumberTaken(int number, int year, int notaryId, boolean auxiliary, Integer excludedFolioId) {
        return folios.existsNumberByNotaryYearAndType(number, notaryId, year, auxiliary, excludedFolioId);
    }

    private void refuse(ProtocolNumberRule rule, Integer number, Folio folio) {
        throw conflict(rule, number, folio);
    }

    private ProtocolNumberConflictException conflict(ProtocolNumberRule rule, Integer number, Folio folio) {
        boolean auxiliary = folio != null
                && folio.getFkIdFolioType() != null
                && folio.getFkIdFolioType().isIsAuxiliary();
        return new ProtocolNumberConflictException(
                rule,
                number,
                folio == null ? null : notaryId(folio),
                folio == null ? null : folio.getYear(),
                auxiliary);
    }

    private static boolean isUsedStatus(String status) {
        return "Utilizado".equals(status);
    }

    private static Integer notaryId(Folio folio) {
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
}
