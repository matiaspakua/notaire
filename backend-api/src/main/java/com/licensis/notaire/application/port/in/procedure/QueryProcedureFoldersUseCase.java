package com.licensis.notaire.application.port.in.procedure;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.procedure.ProcedureFolderView;

/**
 * Inbound query port for procedure folders (issue #1795).
 */
public interface QueryProcedureFoldersUseCase {

    Optional<ProcedureFolderView> findById(Integer id);

    List<ProcedureFolderView> search(Integer managementId, Integer procedureId);
}
