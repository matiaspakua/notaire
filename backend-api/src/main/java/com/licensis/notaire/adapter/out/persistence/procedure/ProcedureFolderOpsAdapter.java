package com.licensis.notaire.adapter.out.persistence.procedure;

import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.licensis.notaire.application.port.out.procedure.ProcedureFolderOpsPort;
import com.licensis.notaire.business.ProcedureFolder;
import com.licensis.notaire.domain.procedure.ProcedureFolderView;
import com.licensis.notaire.dto.DtoProcedureFolder;
import com.licensis.notaire.exception.BusinessValidationException;
import com.licensis.notaire.exception.ResourceNotFoundException;

/**
 * Persistence/ops adapter for procedure folders. Holds entity access previously on
 * {@code ProcedureFolderController} (issue #1795).
 */
@Component
public class ProcedureFolderOpsAdapter implements ProcedureFolderOpsPort {

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    static DtoProcedureFolder toDto(ProcedureFolderView view) {
        return JSON.convertValue(view, DtoProcedureFolder.class);
    }

    static ProcedureFolderView toView(DtoProcedureFolder dto) {
        return JSON.convertValue(dto, ProcedureFolderView.class);
    }

    private final ProcedureFolderService procedureFolderService;

    public ProcedureFolderOpsAdapter(ProcedureFolderService procedureFolderService) {
        this.procedureFolderService = procedureFolderService;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProcedureFolderView> findById(Integer id) {
        return procedureFolderService.findById(id).map(ProcedureFolderLegacyMapper::toDto)
                .map(ProcedureFolderOpsAdapter::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedureFolderView> search(Integer managementId, Integer procedureId) {
        List<ProcedureFolder> folders;
        if (procedureId != null) {
            folders = procedureFolderService.findByProcedure(procedureId).map(List::of).orElse(List.of());
        } else if (managementId != null) {
            folders = procedureFolderService.findByManagement(managementId);
        } else {
            folders = List.of();
        }
        return folders.stream().map(ProcedureFolderLegacyMapper::toDto).map(ProcedureFolderOpsAdapter::toView).toList();
    }

    @Override
    public HoldResult putOnHold(Integer id, String reason) {
        try {
            return new HoldResult.Ok(toView(ProcedureFolderLegacyMapper.toDto(procedureFolderService.putOnHold(id, reason))));
        } catch (ResourceNotFoundException e) {
            return new HoldResult.NotFound();
        } catch (BusinessValidationException e) {
            return new HoldResult.BadRequest(e.getMessage());
        }
    }
}
