package com.licensis.notaire.unit;

import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ResourceNotFoundException;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatus;
import com.licensis.notaire.business.DeedManagement;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureType;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinition;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowNode;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowTransition;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusRepository;
import com.licensis.notaire.repository.DeedManagementRepository;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowTransitionRepository;
import com.licensis.notaire.adapter.out.persistence.management.ManagementStatusLogService;
import com.licensis.notaire.adapter.out.persistence.management.ManagementTransitionService;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@RequirementCoverage({"CU83"})
@DisplayName("ManagementTransitionService Tests")
@ExtendWith(MockitoExtension.class)
class ManagementTransitionServiceTest {

    @Mock
    private DeedManagementRepository managementRepository;

    @Mock
    private ManagementStatusRepository statusRepository;

    @Mock
    private WorkflowTransitionRepository workflowTransitionRepository;

    @Mock
    private ManagementStatusLogService statusLogService;

    @InjectMocks
    private ManagementTransitionService managementTransitionService;

    private DeedManagement management;
    private ManagementStatus initialStatus;
    private ManagementStatus statusDestination;
    private WorkflowDefinition workflowDefinition;
    private WorkflowNode originNode;
    private WorkflowNode destinationNode;

    @BeforeEach
    void setUp() {
        initialStatus = new ManagementStatus(1, "Iniciada");
        statusDestination = new ManagementStatus(2, "In procedure");

        workflowDefinition = new WorkflowDefinition(1);

        ProcedureType typeProcedure = new ProcedureType();
        typeProcedure.setWorkflowDefinition(workflowDefinition);

        Procedure procedure = new Procedure();
        procedure.setFkIdProcedureType(typeProcedure);

        management = new DeedManagement();
        management.setIdManagement(1);
        management.setFkIdManagementStatus(initialStatus);
        management.setProcedureList(List.of(procedure));

        originNode = new WorkflowNode(1);
        originNode.setManagementStatus(initialStatus);

        destinationNode = new WorkflowNode(2);
        destinationNode.setManagementStatus(statusDestination);
    }

    @Test
    @DisplayName("Should apply valid transition")
    void shouldApplyValidTransition() {
        WorkflowTransition transition = new WorkflowTransition(1);
        transition.setOriginNode(originNode);
        transition.setDestinationNode(destinationNode);

        when(managementRepository.findById(1)).thenReturn(Optional.of(management));
        when(statusRepository.findByName("In procedure")).thenReturn(Optional.of(statusDestination));
        when(workflowTransitionRepository.findByWorkflowDefinitionId(1)).thenReturn(List.of(transition));
        when(managementRepository.save(management)).thenReturn(management);

        DeedManagement result = managementTransitionService.transition(1, "In procedure");

        assertThat(result.getFkIdManagementStatus()).isEqualTo(statusDestination);
    }

    @Test
    @DisplayName("Should reject invalid transition")
    void shouldRejectInvalidTransition() {
        when(managementRepository.findById(1)).thenReturn(Optional.of(management));
        when(statusRepository.findByName("In procedure")).thenReturn(Optional.of(statusDestination));
        when(workflowTransitionRepository.findByWorkflowDefinitionId(1)).thenReturn(List.of());

        assertThatThrownBy(() -> managementTransitionService.transition(1, "In procedure"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Iniciada")
                .hasMessageContaining("In procedure");
    }

    @Test
    @DisplayName("Should reject transition when management has no workflow definition")
    void shouldRejectTransitionWhenNoWorkflowDefinition() {
        Procedure procedureWithoutType = new Procedure();
        management.setProcedureList(List.of(procedureWithoutType));

        when(managementRepository.findById(1)).thenReturn(Optional.of(management));

        assertThatThrownBy(() -> managementTransitionService.transition(1, "In procedure"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("workflow");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when management does not exist")
    void shouldRejectTransitionWhenManagementNotFound() {
        when(managementRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> managementTransitionService.transition(999, "In procedure"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }
}
