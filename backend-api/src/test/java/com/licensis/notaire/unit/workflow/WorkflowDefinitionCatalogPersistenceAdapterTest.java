package com.licensis.notaire.unit.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinitionCatalogPersistenceAdapter;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinitionRepository;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowNode;
import com.licensis.notaire.domain.workflow.WorkflowDefinitionInUseException;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowNodeRepository;

/**
 * Dropping the inverse node and transition collections must not drop the check that refuses to
 * delete a workflow definition that still has nodes (issue #2348, ADR-037).
 */
@DisplayName("Workflow definition delete-in-use (issue #2348)")
class WorkflowDefinitionCatalogPersistenceAdapterTest {

    private final WorkflowDefinitionRepository definitions = mock(WorkflowDefinitionRepository.class);
    private final WorkflowNodeRepository nodes = mock(WorkflowNodeRepository.class);
    private final WorkflowDefinitionCatalogPersistenceAdapter adapter =
            new WorkflowDefinitionCatalogPersistenceAdapter(definitions, nodes);

    @Test
    @DisplayName("a definition that still has a node is in use")
    void usedWhenANodeReferencesIt() {
        when(nodes.findByWorkflowDefinitionId(4)).thenReturn(List.of(new WorkflowNode()));
        when(nodes.findByWorkflowDefinitionId(8)).thenReturn(List.of());

        assertThat(adapter.hasNodes(4)).isTrue();
        assertThat(adapter.hasNodes(8)).isFalse();
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still an in-use error")
    void integrityFailureRejectsDelete() {
        when(definitions.existsById(4)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("fk")).when(definitions).flush();

        assertThatThrownBy(() -> adapter.deleteById(4)).isInstanceOf(WorkflowDefinitionInUseException.class);
    }
}
