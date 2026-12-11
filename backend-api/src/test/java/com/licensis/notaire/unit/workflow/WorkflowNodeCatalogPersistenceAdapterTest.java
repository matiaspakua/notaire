package com.licensis.notaire.unit.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusRepository;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinitionRepository;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowNodeCatalogPersistenceAdapter;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowNodeRepository;
import com.licensis.notaire.domain.workflow.WorkflowNodeInUseException;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowTransitionRepository;

/**
 * A workflow node that a transition still uses cannot be deleted (issue #2348, ADR-037).
 */
@DisplayName("Workflow node delete-in-use (issue #2348)")
class WorkflowNodeCatalogPersistenceAdapterTest {

    private final WorkflowNodeRepository nodes = mock(WorkflowNodeRepository.class);
    private final WorkflowTransitionRepository transitions = mock(WorkflowTransitionRepository.class);
    private final WorkflowNodeCatalogPersistenceAdapter adapter = new WorkflowNodeCatalogPersistenceAdapter(
            nodes,
            mock(WorkflowDefinitionRepository.class),
            mock(ManagementStatusRepository.class),
            transitions);

    @Test
    @DisplayName("a node used as an origin or destination is in use")
    void usedWhenATransitionReferencesIt() {
        when(transitions.existsByOriginNodeIdOrDestinationNodeId(4, 4)).thenReturn(true);
        when(transitions.existsByOriginNodeIdOrDestinationNodeId(8, 8)).thenReturn(false);

        assertThat(adapter.hasTransitions(4)).isTrue();
        assertThat(adapter.hasTransitions(8)).isFalse();
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still an in-use error")
    void integrityFailureRejectsDelete() {
        when(nodes.existsById(4)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("fk")).when(nodes).flush();

        assertThatThrownBy(() -> adapter.deleteById(4)).isInstanceOf(WorkflowNodeInUseException.class);
    }
}
