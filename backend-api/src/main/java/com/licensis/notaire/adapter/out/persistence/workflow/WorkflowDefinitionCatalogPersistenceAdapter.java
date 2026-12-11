package com.licensis.notaire.adapter.out.persistence.workflow;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.workflow.WorkflowDefinitionCatalogPort;
import com.licensis.notaire.domain.workflow.WorkflowDefinitionNotFoundException;
import com.licensis.notaire.repository.WorkflowNodeRepository;

/**
 * Maps the workflow-definition row to the pure domain type (issue #1728, ADR-037).
 */
@Component
public class WorkflowDefinitionCatalogPersistenceAdapter implements WorkflowDefinitionCatalogPort {

    private final WorkflowDefinitionRepository definitions;
    private final WorkflowNodeRepository nodes;

    public WorkflowDefinitionCatalogPersistenceAdapter(
            WorkflowDefinitionRepository definitions, WorkflowNodeRepository nodes) {
        this.definitions = definitions;
        this.nodes = nodes;
    }

    @Override
    public List<com.licensis.notaire.domain.workflow.WorkflowDefinition> findAll() {
        return definitions.findAll().stream().map(WorkflowDefinitionCatalogPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<com.licensis.notaire.domain.workflow.WorkflowDefinition> findById(int id) {
        return definitions.findById(id).map(WorkflowDefinitionCatalogPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsById(int id) {
        return definitions.existsById(id);
    }

    @Override
    public boolean hasNodes(int id) {
        return !nodes.findByWorkflowDefinitionId(id).isEmpty();
    }

    @Override
    public com.licensis.notaire.domain.workflow.WorkflowDefinition save(
            com.licensis.notaire.domain.workflow.WorkflowDefinition definition) {
        WorkflowDefinition entity = definition.id() == null
                ? new WorkflowDefinition()
                : definitions
                        .findById(definition.id())
                        .orElseThrow(() -> new WorkflowDefinitionNotFoundException(definition.id()));
        entity.setName(definition.name());
        entity.setDescription(definition.description());
        entity.setActive(definition.active());
        if (definition.id() != null) {
            entity.setVersion(definition.version());
        }
        return toDomain(definitions.save(entity));
    }

    @Override
    public boolean deleteById(int id) {
        if (!definitions.existsById(id)) {
            return false;
        }
        try {
            definitions.deleteById(id);
            definitions.flush();
        } catch (DataIntegrityViolationException referenced) {
            throw new com.licensis.notaire.domain.workflow.WorkflowDefinitionInUseException(
                    com.licensis.notaire.domain.workflow.WorkflowDefinitionInUseException.DELETE_MESSAGE, referenced);
        }
        return true;
    }

    private static com.licensis.notaire.domain.workflow.WorkflowDefinition toDomain(WorkflowDefinition entity) {
        return com.licensis.notaire.domain.workflow.WorkflowDefinition.restore(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive(),
                entity.getVersion());
    }
}
