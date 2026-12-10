package com.licensis.notaire.application.port.in.procedure;

import com.licensis.notaire.application.port.out.procedure.ProcedureTypeOpsPort.DeleteResult;
import com.licensis.notaire.application.port.out.procedure.ProcedureTypeOpsPort.SaveResult;
import com.licensis.notaire.application.port.out.procedure.ProcedureTypeOpsPort.WorkflowAssignResult;
import com.licensis.notaire.domain.procedure.ProcedureTypeView;

/**
 * Write-side inbound port for procedure types (issue #1791).
 */
public interface ManageProcedureTypesUseCase {

    SaveResult create(ProcedureTypeView dto);

    SaveResult update(Integer id, ProcedureTypeView dto);

    DeleteResult delete(Integer id);

    WorkflowAssignResult assignWorkflow(Integer id, Integer workflowDefinitionId);
}
