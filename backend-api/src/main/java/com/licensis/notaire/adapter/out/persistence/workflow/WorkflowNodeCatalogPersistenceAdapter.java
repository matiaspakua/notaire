package com.licensis.notaire.adapter.out.persistence.workflow;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.workflow.WorkflowNodeCatalogPort;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.domain.workflow.WorkflowNodeKind;
import com.licensis.notaire.domain.workflow.WorkflowNodeNotFoundException;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusRepository;
import com.licensis.notaire.repository.WorkflowTransitionRepository;

/**
 * Maps the workflow-node row to the pure domain type (issue #1729, ADR-037).
 */
@Component
public class WorkflowNodeCatalogPersistenceAdapter implements WorkflowNodeCatalogPort {

    private final WorkflowNodeRepository nodes;
    private final WorkflowDefinitionRepository definitions;
    private final ManagementStatusRepository statuses;
    private final WorkflowTransitionRepository transitions;

    public WorkflowNodeCatalogPersistenceAdapter(
            WorkflowNodeRepository nodes,
            WorkflowDefinitionRepository definitions,
            ManagementStatusRepository statuses,
            WorkflowTransitionRepository transitions) {
        this.nodes = nodes;
        this.definitions = definitions;
        this.statuses = statuses;
        this.transitions = transitions;
    }

    @Override
    public List<com.licensis.notaire.domain.workflow.WorkflowNode> findByWorkflowDefinitionId(
            int workflowDefinitionId) {
        return nodes.findByWorkflowDefinitionId(workflowDefinitionId).stream()
                .map(WorkflowNodeCatalogPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<com.licensis.notaire.domain.workflow.WorkflowNode> findById(int id) {
        return nodes.findById(id).map(WorkflowNodeCatalogPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsById(int id) {
        return nodes.existsById(id);
    }

    @Override
    public boolean hasTransitions(int id) {
        return transitions.existsByOriginNodeIdOrDestinationNodeId(id, id);
    }

    @Override
    public com.licensis.notaire.domain.workflow.WorkflowNode save(
            com.licensis.notaire.domain.workflow.WorkflowNode node) {
        WorkflowNode entity = node.id() == null
                ? new WorkflowNode()
                : nodes.findById(node.id()).orElseThrow(() -> new WorkflowNodeNotFoundException(node.id()));
        if (node.workflowDefinitionId() != null) {
            WorkflowDefinition definition = definitions
                    .findById(node.workflowDefinitionId())
                    .orElseThrow(() -> new WorkflowNodeNotFoundException(node.workflowDefinitionId()));
            entity.setWorkflowDefinition(definition);
        }
        if (node.statusManagementId() != null) {
            ManagementStatus status = statuses
                    .findById(node.statusManagementId())
                    .orElseThrow(() -> new WorkflowNodeNotFoundException(node.statusManagementId()));
            entity.setManagementStatus(status);
        }
        if (node.kind() != null) {
            entity.setType(WorkflowNodeType.valueOf(node.kind().name()));
        }
        entity.setPositionX(node.positionX());
        entity.setPositionY(node.positionY());
        return toDomain(nodes.save(entity));
    }

    @Override
    public boolean deleteById(int id) {
        if (!nodes.existsById(id)) {
            return false;
        }
        try {
            nodes.deleteById(id);
            nodes.flush();
        } catch (DataIntegrityViolationException referenced) {
            throw new com.licensis.notaire.domain.workflow.WorkflowNodeInUseException(
                    com.licensis.notaire.domain.workflow.WorkflowNodeInUseException.DELETE_MESSAGE, referenced);
        }
        return true;
    }

    private static com.licensis.notaire.domain.workflow.WorkflowNode toDomain(WorkflowNode entity) {
        WorkflowDefinition definition = entity.getWorkflowDefinition();
        ManagementStatus status = entity.getManagementStatus();
        WorkflowNodeType type = entity.getType();
        return com.licensis.notaire.domain.workflow.WorkflowNode.restore(
                entity.getId(),
                definition == null ? null : definition.getId(),
                status == null ? null : status.getIdManagementStatus(),
                status == null ? null : status.getName(),
                type == null ? null : WorkflowNodeKind.valueOf(type.name()),
                entity.getPositionX(),
                entity.getPositionY(),
                entity.getVersion());
    }
}
