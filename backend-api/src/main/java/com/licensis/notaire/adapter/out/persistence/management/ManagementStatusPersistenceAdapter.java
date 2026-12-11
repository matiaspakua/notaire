package com.licensis.notaire.adapter.out.persistence.management;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.management.ManagementStatusCatalogPort;
import com.licensis.notaire.application.port.out.management.ManagementStatusUsagePort;
import com.licensis.notaire.domain.management.ManagementStatusNotFoundException;
import com.licensis.notaire.domain.management.ManagementStatusReferencedException;
import com.licensis.notaire.repository.DeedManagementRepository;

/**
 * Maps the slice JPA entity to the pure domain type (issue #1719, #2348, ADR-037).
 */
@Component
public class ManagementStatusPersistenceAdapter implements ManagementStatusCatalogPort, ManagementStatusUsagePort {

    private final ManagementStatusRepository statuses;
    private final DeedManagementRepository deedManagements;

    public ManagementStatusPersistenceAdapter(
            ManagementStatusRepository statuses, DeedManagementRepository deedManagements) {
        this.statuses = statuses;
        this.deedManagements = deedManagements;
    }

    @Override
    public List<com.licensis.notaire.domain.management.ManagementStatus> findAll() {
        return statuses.findAll().stream().map(ManagementStatusPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<com.licensis.notaire.domain.management.ManagementStatus> findByNameContaining(String text) {
        return statuses.findByNameContaining(text).stream().map(ManagementStatusPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<com.licensis.notaire.domain.management.ManagementStatus> findById(int id) {
        return statuses.findById(id).map(ManagementStatusPersistenceAdapter::toDomain);
    }

    @Override
    public com.licensis.notaire.domain.management.ManagementStatus save(
            com.licensis.notaire.domain.management.ManagementStatus status) {
        ManagementStatus entity = status.id() == null
                ? new ManagementStatus()
                : statuses.findById(status.id()).orElseThrow(() -> new ManagementStatusNotFoundException(status.id()));
        entity.setName(status.name());
        entity.setNotes(status.notes());
        return toDomain(statuses.save(entity));
    }

    @Override
    public boolean deleteById(int id) {
        if (!statuses.existsById(id)) {
            return false;
        }
        try {
            statuses.deleteById(id);
            statuses.flush();
        } catch (DataIntegrityViolationException referenced) {
            throw new ManagementStatusReferencedException(referenced);
        }
        return true;
    }

    @Override
    public boolean isUsedByDeedManagements(int id) {
        return !deedManagements.findByFkIdManagementStatusIdManagementStatus(id).isEmpty();
    }

    private static com.licensis.notaire.domain.management.ManagementStatus toDomain(ManagementStatus entity) {
        return com.licensis.notaire.domain.management.ManagementStatus.restore(
                entity.getIdManagementStatus(), entity.getName(), entity.getNotes(), entity.getVersion());
    }
}
