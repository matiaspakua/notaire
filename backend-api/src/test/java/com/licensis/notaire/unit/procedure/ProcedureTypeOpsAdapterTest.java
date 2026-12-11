package com.licensis.notaire.unit.procedure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeOpsAdapter;
import com.licensis.notaire.adapter.out.persistence.procedure.ProcedureTypeRepository;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinitionRepository;
import com.licensis.notaire.application.port.out.procedure.ProcedureTypeOpsPort;
import com.licensis.notaire.application.port.out.procedure.ProcedureTypeOpsPort.DeleteResult;
import com.licensis.notaire.repository.BudgetTemplateRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.repository.ProcedureTemplateRepository;

/**
 * Dropping the inverse collections must not drop the check that refuses to delete a procedure type
 * that templates or procedures still use (issue #2348, ADR-037).
 */
@DisplayName("Procedure type delete-in-use (issue #2348)")
class ProcedureTypeOpsAdapterTest {

    private final ProcedureTypeRepository types = mock(ProcedureTypeRepository.class);
    private final BudgetTemplateRepository budgetTemplates = mock(BudgetTemplateRepository.class);
    private final ProcedureRepository procedures = mock(ProcedureRepository.class);
    private final ProcedureTemplateRepository procedureTemplates = mock(ProcedureTemplateRepository.class);
    private ProcedureTypeOpsAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ProcedureTypeOpsAdapter(
                types, budgetTemplates, procedures, procedureTemplates, mock(WorkflowDefinitionRepository.class));
        unused();
    }

    private void unused() {
        when(procedureTemplates.findByProcedureTypeIdProcedureType(4)).thenReturn(List.of());
        when(budgetTemplates.findByProcedureTypeIdProcedureType(4)).thenReturn(List.of());
        when(procedures.findByFkIdProcedureTypeIdProcedureType(4)).thenReturn(List.of());
    }

    @Test
    @DisplayName("a procedure template that still names the type marks it in use")
    void usedByAProcedureTemplate() {
        when(types.existsById(4)).thenReturn(true);
        when(procedureTemplates.findByProcedureTypeIdProcedureType(4))
                .thenReturn(Collections.singletonList(null));

        assertThat(adapter.isInUse(4)).contains(true);
    }

    @Test
    @DisplayName("a budget template that still names the type marks it in use")
    void usedByABudgetTemplate() {
        when(types.existsById(4)).thenReturn(true);
        when(budgetTemplates.findByProcedureTypeIdProcedureType(4)).thenReturn(Collections.singletonList(null));

        assertThat(adapter.delete(4)).isInstanceOf(DeleteResult.InUse.class);
        verify(types, never()).deleteById(4);
    }

    @Test
    @DisplayName("a procedure that still names the type marks it in use")
    void usedByAProcedure() {
        when(types.existsById(4)).thenReturn(true);
        when(procedures.findByFkIdProcedureTypeIdProcedureType(4)).thenReturn(Collections.singletonList(null));

        assertThat(adapter.delete(4)).isInstanceOf(ProcedureTypeOpsPort.DeleteResult.InUse.class);
    }

    @Test
    @DisplayName("a foreign-key violation while deleting is still an in-use result")
    void integrityFailureRejectsDelete() {
        when(types.existsById(4)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("fk")).when(types).flush();

        assertThat(adapter.delete(4)).isInstanceOf(DeleteResult.InUse.class);
    }
}
