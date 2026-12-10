package com.licensis.notaire.application.port.out.procedure;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.procedure.ProcedureFolderView;

/**
 * Outbound persistence/ops port for procedure folders (issue #1795).
 * Returns domain views so the application layer stays free of entities and web DTOs.
 */
public interface ProcedureFolderOpsPort {

    sealed interface HoldResult {
        record Ok(ProcedureFolderView dto) implements HoldResult {}

        record NotFound() implements HoldResult {}

        record BadRequest(String message) implements HoldResult {}
    }

    Optional<ProcedureFolderView> findById(Integer id);

    /**
     * Prefer {@code procedureId} when both are set (matches prior controller behaviour).
     */
    List<ProcedureFolderView> search(Integer managementId, Integer procedureId);

    HoldResult putOnHold(Integer id, String reason);
}
