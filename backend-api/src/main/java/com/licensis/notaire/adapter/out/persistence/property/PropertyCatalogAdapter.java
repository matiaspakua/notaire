package com.licensis.notaire.adapter.out.persistence.property;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.property.PropertyCatalogPort;
import com.licensis.notaire.domain.property.PropertyDetails;
import com.licensis.notaire.domain.property.PropertyNotFoundException;
import com.licensis.notaire.domain.property.PropertyReferencedException;

import jakarta.persistence.EntityManager;

/**
 * Maps the slice JPA entity to the pure domain type (issue #1702, #2348, ADR-037).
 */
@Component
public class PropertyCatalogAdapter implements PropertyCatalogPort {

    private final PropertyRepository properties;
    private final EntityManager entityManager;

    public PropertyCatalogAdapter(PropertyRepository properties, EntityManager entityManager) {
        this.properties = properties;
        this.entityManager = entityManager;
    }

    @Override
    public List<com.licensis.notaire.domain.property.Property> findAll() {
        return properties.findAll().stream().map(PropertyCatalogAdapter::toDomain).toList();
    }

    @Override
    public Optional<com.licensis.notaire.domain.property.Property> findById(int id) {
        return properties.findById(id).map(PropertyCatalogAdapter::toDomain);
    }

    @Override
    public com.licensis.notaire.domain.property.Property save(com.licensis.notaire.domain.property.Property property) {
        Property entity = property.id() == null
                ? new Property()
                : properties.findById(property.id()).orElseThrow(() -> new PropertyNotFoundException(property.id()));
        PropertyDetails details = property.details();
        entity.setCadastralDesignation(details.cadastralDesignation());
        entity.setFiscalAppraisal(details.fiscalAppraisal());
        entity.setAddress(details.address());
        entity.setNotes(details.notes());
        entity.setRegistrationNumber(details.registrationNumber());
        entity.setVolumeFolioLandRecord(details.volumeFolioLandRecord());
        entity.setBoundaries(details.boundaries());
        return toDomain(properties.save(entity));
    }

    @Override
    public boolean deleteById(int id) {
        if (!properties.existsById(id)) {
            return false;
        }
        Long used = entityManager
                .createQuery("SELECT COUNT(p) FROM Procedure p WHERE p.fkIdProperty.idProperty = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        if (used != null && used > 0) {
            throw new PropertyReferencedException();
        }
        try {
            properties.deleteById(id);
            properties.flush();
        } catch (DataIntegrityViolationException referenced) {
            throw new PropertyReferencedException(referenced);
        }
        return true;
    }

    private static com.licensis.notaire.domain.property.Property toDomain(Property entity) {
        return com.licensis.notaire.domain.property.Property.restore(entity.getIdProperty(),
                new PropertyDetails(entity.getCadastralDesignation(), entity.getFiscalAppraisal(), entity.getAddress(),
                        entity.getNotes(), entity.getRegistrationNumber(), entity.getVolumeFolioLandRecord(),
                        entity.getBoundaries()),
                entity.getVersion());
    }
}
