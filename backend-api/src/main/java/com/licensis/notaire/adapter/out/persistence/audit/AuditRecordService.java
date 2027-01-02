package com.licensis.notaire.adapter.out.persistence.audit;

import com.licensis.notaire.dto.DtoPerson;
import com.licensis.notaire.dto.DtoAuditRecord;
import com.licensis.notaire.dto.DtoUser;
import com.licensis.notaire.business.Person;
import com.licensis.notaire.business.AuditRecord;
import com.licensis.notaire.business.User;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.repository.AuditRecordRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * Audit persistence helper (CU23). Outbound adapter helper (issue #1890).
 */
@Service
public class AuditRecordService {

    private static final Logger logger = LoggerFactory.getLogger(AuditRecordService.class);

    private final AuditRecordRepository repository;

    public AuditRecordService(AuditRecordRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AuditRecord> findAll() {
        logger.debug("Finding all AuditRecord");
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public List<DtoAuditRecord> findAllAsDto() {
        logger.debug("Finding all AuditRecord as DTO");
        return repository.findAllWithUser().stream()
                .map(AuditRecordService::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<AuditRecord> findAll(Pageable pageable) {
        logger.debug("Finding page of AuditRecord: {}", pageable);
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<DtoAuditRecord> findAllAsDto(Pageable pageable) {
        logger.debug("Finding page of AuditRecord as DTO: {}", pageable);
        return repository.findAll(pageable).map(AuditRecordService::toDto);
    }

    @Transactional(readOnly = true)
    public Page<AuditRecord> findByModule(String module, Pageable pageable) {
        logger.debug("Finding AuditRecord by module={} page={}", module, pageable);
        return repository.findByModule(module, pageable);
    }

    @Transactional(readOnly = true)
    public Page<DtoAuditRecord> findByModuleAsDto(String module, Pageable pageable) {
        logger.debug("Finding AuditRecord by module={} page={} as DTO", module, pageable);
        return repository.findByModule(module, pageable).map(AuditRecordService::toDto);
    }

    @Transactional(readOnly = true)
    public Page<AuditRecord> findByUserId(Integer idUser, Pageable pageable) {
        logger.debug("Finding AuditRecord by userId={} page={}", idUser, pageable);
        return repository.findByFkIdUserIdUser(idUser, pageable);
    }

    @Transactional(readOnly = true)
    public Page<DtoAuditRecord> findByUserIdAsDto(Integer idUser, Pageable pageable) {
        logger.debug("Finding AuditRecord by userId={} page={} as DTO", idUser, pageable);
        return repository.findByFkIdUserIdUser(idUser, pageable)
                .map(AuditRecordService::toDto);
    }

    /**
     * #1545 / CU23: paged search by module, user and an inclusive calendar-day range
     * (business time zone = JVM default, as elsewhere). Every filter is optional.
     */
    @Transactional(readOnly = true)
    public Page<DtoAuditRecord> searchAsDto(String module, Integer idUser, LocalDate from, LocalDate to,
            Pageable pageable) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessValidationException("'from' must be on or before 'to'");
        }
        ZoneId zone = ZoneId.systemDefault();
        Date fromInclusive = from == null ? null : Date.from(from.atStartOfDay(zone).toInstant());
        Date toExclusive = to == null ? null : Date.from(to.plusDays(1).atStartOfDay(zone).toInstant());
        String moduleFilter = module == null || module.isBlank() ? null : module;
        return search(moduleFilter, idUser, fromInclusive, toExclusive, pageable)
                .map(AuditRecordService::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<AuditRecord> findById(Integer id) {
        logger.debug("Finding AuditRecord by id: {}", id);
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<DtoAuditRecord> findByIdAsDto(Integer id) {
        logger.debug("Finding AuditRecord by id as DTO: {}", id);
        return repository.findByIdWithUser(id).map(AuditRecordService::toDto);
    }

    @Transactional(readOnly = true)
    public List<AuditRecord> findByUserId(Integer idUser) {
        logger.debug("Finding AuditRecord by user id: {}", idUser);
        return repository.findByFkIdUserIdUser(idUser);
    }

    @Transactional(readOnly = true)
    public List<DtoAuditRecord> findByUserIdAsDto(Integer idUser) {
        logger.debug("Finding AuditRecord by user id as DTO: {}", idUser);
        return repository.findByUserIdWithUser(idUser).stream()
                .map(AuditRecordService::toDto)
                .toList();
    }

    // REQUIRES_NEW: Person reads run in a read-only transaction, and PostgreSQL refuses the audit INSERT there
    // (H2 does not), which turned every audited read into a 500 (#1635).
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String module, String operationDetail, Date date, Integer userId) {
        logger.debug("Saving AuditRecord: module={}, detail={}, userId={}", module, operationDetail, userId);
        AuditRecord auditRecord = new AuditRecord();
        auditRecord.setModule(module);
        auditRecord.setOperationDetail(operationDetail);
        auditRecord.setDate(date);
        auditRecord.setFkIdUser(new User(userId));
        repository.save(auditRecord);
    }

    private Page<AuditRecord> search(String module, Integer idUser, Date fromInclusive, Date toExclusive,
            Pageable pageable) {
        Specification<AuditRecord> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (module != null) {
                predicates.add(cb.equal(root.get("module"), module));
            }
            if (idUser != null) {
                predicates.add(cb.equal(root.get("fkIdUser").get("idUser"), idUser));
            }
            if (fromInclusive != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Date>get("date"), fromInclusive));
            }
            if (toExclusive != null) {
                predicates.add(cb.lessThan(root.<Date>get("date"), toExclusive));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return repository.findAll(spec, pageable);
    }

    /**
     * Maps a {@link AuditRecord} entity to its DTO inside the current
     * transaction so that the LAZY {@code fkIdUser} association can be
     * dereferenced safely.
     */
    public static DtoAuditRecord toDto(AuditRecord entity) {
        DtoAuditRecord dto = new DtoAuditRecord();
        dto.setIdAuditRecord(entity.getIdAuditRecord());
        dto.setOperationDetail(entity.getOperationDetail());
        dto.setModule(entity.getModule());
        dto.setDate(entity.getDate());

        User user = entity.getFkIdUser();
        if (user != null) {
            DtoUser dtoUser = new DtoUser();
            dtoUser.setIdUser(user.getIdUser());
            dtoUser.setName(user.getName());
            dtoUser.setType(user.getType());
            dtoUser.setStatus(user.getStatus());

            Person person = user.getFkIdPerson();
            if (person != null) {
                DtoPerson dtoPerson = new DtoPerson();
                dtoPerson.setId(person.getPersonId());
                dtoPerson.setFirstName(person.getFirstName());
                dtoPerson.setLastName(person.getLastName());
                dtoUser.setPersons(dtoPerson);
            }

            dto.setUsers(dtoUser);
        }
        return dto;
    }
}
