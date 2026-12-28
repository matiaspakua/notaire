package com.licensis.notaire.adapter.out.persistence.deed;

import com.licensis.notaire.adapter.out.persistence.folio.ProtocolNumberGuard;
import com.licensis.notaire.application.port.in.deed.ValidateDeedNumberingUseCase;
import com.licensis.notaire.domain.deed.DeedNumberingValidationResult;
import com.licensis.notaire.domain.folio.ProtocolNumberRule;
import com.licensis.notaire.exception.ProtocolNumberConflictException;
import com.licensis.notaire.exception.UnjustifiedNumberingGapException;
import com.licensis.notaire.business.Deed;
import com.licensis.notaire.business.Folio;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.repository.DeedRepository;
import com.licensis.notaire.repository.FolioRepository;
import com.licensis.notaire.repository.PersonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
@Transactional
public class DeedService {

    private static final Logger logger = LoggerFactory.getLogger(DeedService.class);

    private final DeedRepository deedRepository;
    private final PersonRepository personRepository;
    private final FolioRepository folioRepository;
    private final ValidateDeedNumberingUseCase validateDeedNumberingUseCase;
    private final ProtocolNumberGuard protocolNumberGuard;

    @PersistenceContext
    private EntityManager entityManager;

    public DeedService(DeedRepository deedRepository, PersonRepository personRepository,
            FolioRepository folioRepository, ValidateDeedNumberingUseCase validateDeedNumberingUseCase,
            ProtocolNumberGuard protocolNumberGuard) {
        this.deedRepository = deedRepository;
        this.personRepository = personRepository;
        this.folioRepository = folioRepository;
        this.validateDeedNumberingUseCase = validateDeedNumberingUseCase;
        this.protocolNumberGuard = protocolNumberGuard;
    }

    @Transactional(readOnly = true)
    public Page<Deed> findAllPaged(Pageable pageable) {
        return deedRepository.findAll(pageable);
    }

    /** One page of deeds, only those in {@code status} when it is not null (issue #1340). */
    @Transactional(readOnly = true)
    public Page<Deed> findAllPaged(String status, Pageable pageable) {
        return status == null ? deedRepository.findAll(pageable) : deedRepository.findByStatus(status, pageable);
    }

    public List<Deed> findAll() {
        logger.debug("Finding all deeds");
        return deedRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Deed> findById(Integer id) {
        logger.debug("Finding deed by id: {}", id);
        return deedRepository.findById(id);
    }

    public Deed save(Deed entity) {
        logger.info("Saving deed with number: {}", entity.getNumber());
        // An edit changes the deed number before these checks. A query would otherwise
        // flush that number, the exclusion rule would fire, and the answer would be 400
        // instead of the named 409 (issue #2614).
        FlushModeType previousFlush = FlushModeType.AUTO;
        if (entityManager != null) {
            previousFlush = entityManager.getFlushMode();
            entityManager.setFlushMode(FlushModeType.COMMIT);
        }
        Folio folio = null;
        try {
            // Resolve the folio while the transaction can still query. After a failed
            // write PostgreSQL has aborted it, and a later lookup turns a 400 into 500.
            folio = resolveFolioForNumbering(entity).orElse(null);
            if (entity.getIdDeed() != null) {
                protocolNumberGuard.prepareDeedEdit(entity.getIdDeed(), entity.getNumber());
            } else if (entity.getIdFolio() != null) {
                protocolNumberGuard.prepareDeedCreate(entity.getNumber(), entity.getIdFolio());
            }
            validateNumbering(entity);
            Deed saved = deedRepository.save(entity);
            deedRepository.flush();
            return saved;
        } catch (DataIntegrityViolationException ex) {
            throw protocolNumberGuard.translate(
                    ex,
                    folio == null ? null : folio.getNumber(),
                    folio == null ? null : folio.notaryPersonId(),
                    folio == null ? null : folio.getYear(),
                    folio == null || folio.getFkIdFolioType() == null
                            ? null
                            : folio.getFkIdFolioType().isIsAuxiliary(),
                    entity.getNumber());
        } finally {
            if (entityManager != null) {
                entityManager.setFlushMode(previousFlush);
            }
        }
    }

    private void validateNumbering(Deed entity) {
        resolveFolioForNumbering(entity).ifPresent(folio -> {
            Person notary = folio.getFkIdNotaryPerson();
            if (notary == null || notary.getPersonId() == null) {
                return;
            }
            boolean isAuxiliary = folio.getFkIdFolioType() != null && folio.getFkIdFolioType().isIsAuxiliary();
            DeedNumberingValidationResult result = validateDeedNumberingUseCase.validate(
                    entity.getNumber(), notary.getPersonId(), folio.getYear(), isAuxiliary,
                    entity.getNotes(), entity.getIdDeed());

            if (result == DeedNumberingValidationResult.DUPLICATE) {
                throw new ProtocolNumberConflictException(
                        ProtocolNumberRule.DEED_NUMBER_TAKEN,
                        entity.getNumber(),
                        notary.getPersonId(),
                        folio.getYear(),
                        isAuxiliary);
            }
            if (result == DeedNumberingValidationResult.SKIP_UNJUSTIFIED) {
                throw new UnjustifiedNumberingGapException(
                        "The number " + entity.getNumber() + " leaves a gap in the sequence; "
                                + "a justification is required in notes");
            }
        });
    }

    private Optional<Folio> resolveFolioForNumbering(Deed entity) {
        if (entity.getIdDeed() != null) {
            List<Folio> linked = folioRepository.findAllByFkIdDeedIdDeed(entity.getIdDeed());
            if (linked.size() > 1) {
                throw new com.licensis.notaire.exception.BusinessValidationException(
                        "A deed with several folios cannot be edited");
            }
            return linked.stream().findFirst();
        }
        if (entity.getIdFolio() != null) {
            return folioRepository.findById(entity.getIdFolio());
        }
        return Optional.empty();
    }

    public void deleteById(Integer id) {
        logger.info("Deleting deed with id: {}", id);
        deedRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Person> findAvailableNotaries() {
        logger.debug("Finding all available notaries");
        return personRepository.findAllNotaries();
    }

    @Transactional(readOnly = true)
    public List<Deed> searchByNumber(Integer number) {
        logger.debug("Searching deeds by number: {}", number);
        if (number == null) {
            return deedRepository.findAll();
        }
        return deedRepository.findByNumber(number);
    }
}
