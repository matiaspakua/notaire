package com.licensis.notaire.adapter.out.persistence.document;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.licensis.notaire.adapter.out.persistence.budget.BudgetMoneyGuard;
import com.licensis.notaire.application.port.out.document.SubmittedDocumentCatalogPort;
import com.licensis.notaire.application.port.out.document.SubmittedDocumentCatalogPort.PageResult;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.domain.document.SubmittedDocument;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.repository.SubmittedDocumentRepository;
import java.util.ArrayList;

/**
 * Maps the legacy {@code business.SubmittedDocument} JPA entity (kept for external-entity, reports, and other
 * consumers) to the pure domain type (issue #1726).
 */
@Component
public class SubmittedDocumentPersistenceAdapter implements SubmittedDocumentCatalogPort {

    private final SubmittedDocumentRepository documents;
    private final DocumentTypeRepository documentTypes;
    private final ProcedureRepository procedures;
    private final BudgetMoneyGuard budgetMoneyGuard;

    public SubmittedDocumentPersistenceAdapter(
            SubmittedDocumentRepository documents,
            DocumentTypeRepository documentTypes,
            ProcedureRepository procedures,
            BudgetMoneyGuard budgetMoneyGuard) {
        this.documents = documents;
        this.documentTypes = documentTypes;
        this.procedures = procedures;
        this.budgetMoneyGuard = budgetMoneyGuard;
    }

    @Override
    public List<SubmittedDocument> findAll() {
        return documents.findAll().stream().map(SubmittedDocumentPersistenceAdapter::toDomain).toList();
    }

    @Override
    public PageResult findPage(int page, int size, String sort) {
        var result = documents.findAll(PageRequest.of(page, Math.max(size, 1), documentSort(sort)));
        return new PageResult(
                result.getContent().stream().map(SubmittedDocumentPersistenceAdapter::toDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    private static Sort documentSort(String sort) {
        String value = sort == null || sort.isBlank() ? "idSubmittedDocument,desc" : sort;
        String[] parts = value.split(",", 2);
        String property = switch (parts[0].trim()) {
            case "dateEntry" -> "dateEntry";
            default -> "idSubmittedDocument";
        };
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }

    @Override
    public Optional<SubmittedDocument> findById(int id) {
        return documents.findById(id).map(SubmittedDocumentPersistenceAdapter::toDomain);
    }

    @Override
    public SubmittedDocument save(SubmittedDocument document) {
        com.licensis.notaire.business.SubmittedDocument entity = document.id() == null
                ? newEntity()
                : documents
                        .findById(document.id())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Submitted document not found: " + document.id()));
        Integer oldBudgetId = budgetIdOf(entity);
        Integer newBudgetId = budgetIdForProcedure(document.procedureId(), oldBudgetId);
        List<Integer> ids = budgetIds(oldBudgetId, newBudgetId);
        if (ids.isEmpty()) {
            applyDomain(entity, document);
            return toDomain(documents.save(entity));
        }
        Integer documentId = document.id();
        return budgetMoneyGuard.write(ids, () -> {
            com.licensis.notaire.business.SubmittedDocument managed = documentId == null
                    ? entity
                    : documents.findById(documentId).orElseThrow(() -> new ResourceNotFoundException(
                            "Submitted document not found: " + documentId));
            applyDomain(managed, document);
            return toDomain(documents.save(managed));
        });
    }

    @Override
    public boolean existsById(int id) {
        return documents.existsById(id);
    }

    @Override
    public boolean deleteById(int id) {
        if (!documents.existsById(id)) {
            return false;
        }
        Integer budgetId = documents.findById(id).map(this::budgetIdOf).orElse(null);
        if (budgetId == null) {
            documents.deleteById(id);
            return true;
        }
        return budgetMoneyGuard.write(List.of(budgetId), () -> {
            documents.findById(id).ifPresent(this::detachFromProcedure);
            documents.deleteById(id);
            documents.flush();
            return true;
        });
    }

    private Integer budgetIdForProcedure(Integer procedureId, Integer fallback) {
        if (procedureId == null) {
            return fallback;
        }
        return procedures.findById(procedureId)
                .map(procedure -> procedure.getFkIdBudget() != null ? procedure.getFkIdBudget().getIdBudget() : null)
                .orElse(fallback);
    }

    private void detachFromProcedure(com.licensis.notaire.business.SubmittedDocument document) {
        Procedure procedure = document.getFkIdProcedure();
        if (procedure != null && procedure.getSubmittedDocumentList() != null) {
            procedure.getSubmittedDocumentList().remove(document);
        }
        document.setFkIdProcedure(null);
    }

    private Integer budgetIdOf(com.licensis.notaire.business.SubmittedDocument document) {
        Procedure procedure = document.getFkIdProcedure();
        if (procedure == null || procedure.getFkIdBudget() == null) {
            return null;
        }
        return procedure.getFkIdBudget().getIdBudget();
    }

    private static List<Integer> budgetIds(Integer... ids) {
        List<Integer> collected = new ArrayList<>();
        for (Integer id : ids) {
            if (id != null) {
                collected.add(id);
            }
        }
        return collected;
    }

    private void applyDomain(com.licensis.notaire.business.SubmittedDocument entity, SubmittedDocument document) {
        entity.setName(document.name() == null ? "" : document.name());
        entity.setDelivered(document.delivered() != null && document.delivered());
        entity.setDeliveredBy(document.deliveredBy() == null ? "" : document.deliveredBy());
        entity.setExpires(document.expires());
        entity.setDueDays(document.dueDays());
        entity.setPrepared(document.prepared());
        entity.setReleased(document.released());
        entity.setFlagged(document.flagged());
        entity.setReentered(document.reentered());
        entity.setDateEntry(document.dateEntry());
        entity.setDateDue(document.dateDue());

        if (document.documentTypeId() != null) {
            DocumentType type = documentTypes
                    .findById(document.documentTypeId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Document type not found: " + document.documentTypeId()));
            entity.setDocumentType(type);
        }
        if (document.procedureId() != null) {
            Procedure procedure = procedures
                    .findById(document.procedureId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Procedure not found: " + document.procedureId()));
            Procedure previous = entity.getFkIdProcedure();
            if (previous != null && previous.getSubmittedDocumentList() != null
                    && !previous.getIdProcedure().equals(procedure.getIdProcedure())) {
                previous.getSubmittedDocumentList().remove(entity);
            }
            entity.setFkIdProcedure(procedure);
        }
    }

    private static com.licensis.notaire.business.SubmittedDocument newEntity() {
        com.licensis.notaire.business.SubmittedDocument entity = new com.licensis.notaire.business.SubmittedDocument();
        entity.setDelivered(false);
        entity.setName("");
        entity.setPrepared(false);
        entity.setReleased(false);
        entity.setFlagged(false);
        entity.setReentered(false);
        entity.setDeliveredBy("");
        return entity;
    }

    private static SubmittedDocument toDomain(com.licensis.notaire.business.SubmittedDocument entity) {
        DocumentType type = entity.getDocumentType();
        Integer typeId = type != null ? type.getIdDocumentType() : entity.getFkIdDocumentTypeNullable();
        String typeName = type != null ? type.getName() : null;
        Integer procedureId =
                entity.getFkIdProcedure() != null ? entity.getFkIdProcedure().getIdProcedure() : null;
        return SubmittedDocument.restore(
                entity.getIdSubmittedDocument(),
                typeId,
                typeName,
                entity.getDateEntry(),
                entity.getDelivered(),
                procedureId,
                entity.getName(),
                entity.getDeliveredBy(),
                entity.getExpires(),
                entity.getDueDays(),
                entity.getDateDue(),
                entity.getPrepared(),
                Boolean.TRUE.equals(entity.getReleased()),
                Boolean.TRUE.equals(entity.getFlagged()),
                Boolean.TRUE.equals(entity.getReentered()));
    }
}
