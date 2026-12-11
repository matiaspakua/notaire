package com.licensis.notaire.adapter.out.persistence.document;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.document.DocumentTypeCatalogPort;
import com.licensis.notaire.application.port.out.document.DocumentTypeUsagePort;
import com.licensis.notaire.domain.document.DocumentTypeNotFoundException;
import com.licensis.notaire.domain.document.DocumentTypeReferencedException;
import com.licensis.notaire.repository.ProcedureTemplateRepository;
import com.licensis.notaire.repository.SubmittedDocumentRepository;

/**
 * Maps the slice JPA entity to the pure domain type (issue #1705, #2348, ADR-037).
 */
@Component
public class DocumentTypePersistenceAdapter implements DocumentTypeCatalogPort, DocumentTypeUsagePort {

    private final DocumentTypeRepository types;
    private final ProcedureTemplateRepository procedureTemplates;
    private final SubmittedDocumentRepository submittedDocuments;

    public DocumentTypePersistenceAdapter(
            DocumentTypeRepository types,
            ProcedureTemplateRepository procedureTemplates,
            SubmittedDocumentRepository submittedDocuments) {
        this.types = types;
        this.procedureTemplates = procedureTemplates;
        this.submittedDocuments = submittedDocuments;
    }

    @Override
    public List<com.licensis.notaire.domain.document.DocumentType> findAll() {
        return types.findAll().stream().map(DocumentTypePersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<com.licensis.notaire.domain.document.DocumentType> findByNameContaining(String text) {
        return types.findByNameContaining(text).stream().map(DocumentTypePersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<com.licensis.notaire.domain.document.DocumentType> findById(int id) {
        return types.findById(id).map(DocumentTypePersistenceAdapter::toDomain);
    }

    @Override
    public com.licensis.notaire.domain.document.DocumentType save(
            com.licensis.notaire.domain.document.DocumentType type) {
        DocumentType entity = type.id() == null
                ? new DocumentType()
                : types.findById(type.id()).orElseThrow(() -> new DocumentTypeNotFoundException(type.id()));
        entity.setName(type.name());
        entity.setExpires(type.expires());
        entity.setDueDays(type.dueDays());
        entity.setDeliveredBy(type.deliveredBy() == null ? "" : type.deliveredBy());
        entity.setEnabled(type.enabled());
        entity.setReturned(type.returned());
        return toDomain(types.save(entity));
    }

    @Override
    public boolean deleteById(int id) {
        if (!types.existsById(id)) {
            return false;
        }
        try {
            types.deleteById(id);
            types.flush();
        } catch (DataIntegrityViolationException referenced) {
            throw new DocumentTypeReferencedException(referenced);
        }
        return true;
    }

    @Override
    public boolean isInUse(int id) {
        return !procedureTemplates.findByDocumentTypeIdDocumentType(id).isEmpty()
                || submittedDocuments.existsByDocumentTypeIdDocumentType(id);
    }

    private static com.licensis.notaire.domain.document.DocumentType toDomain(DocumentType entity) {
        return com.licensis.notaire.domain.document.DocumentType.restore(
                entity.getIdDocumentType(),
                entity.getName(),
                entity.getExpires(),
                entity.getDueDays(),
                entity.getDeliveredBy(),
                entity.getEnabled(),
                entity.getReturned(),
                entity.getVersion());
    }
}
