package com.licensis.notaire.adapter.out.persistence.procedure;

import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.licensis.notaire.application.port.out.procedure.ProcedureTypeOpsPort;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinition;
import com.licensis.notaire.domain.procedure.ProcedureTypeView;
import com.licensis.notaire.dto.DtoProcedureType;
import com.licensis.notaire.repository.BudgetTemplateRepository;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.repository.ProcedureTemplateRepository;
import com.licensis.notaire.adapter.out.persistence.workflow.WorkflowDefinitionRepository;

/**
 * Persistence/ops adapter for procedure types. Holds repository/entity access previously on
 * {@code ProcedureTypeController} (issue #1791).
 */
@Component
public class ProcedureTypeOpsAdapter implements ProcedureTypeOpsPort {

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    static DtoProcedureType toDto(ProcedureTypeView view) {
        return JSON.convertValue(view, DtoProcedureType.class);
    }

    static ProcedureTypeView toView(DtoProcedureType dto) {
        return JSON.convertValue(dto, ProcedureTypeView.class);
    }

    private final ProcedureTypeRepository repository;
    private final BudgetTemplateRepository budgetTemplateRepository;
    private final ProcedureRepository procedureRepository;
    private final ProcedureTemplateRepository procedureTemplateRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;

    public ProcedureTypeOpsAdapter(
            ProcedureTypeRepository repository,
            BudgetTemplateRepository budgetTemplateRepository,
            ProcedureRepository procedureRepository,
            ProcedureTemplateRepository procedureTemplateRepository,
            WorkflowDefinitionRepository workflowDefinitionRepository) {
        this.repository = repository;
        this.budgetTemplateRepository = budgetTemplateRepository;
        this.procedureRepository = procedureRepository;
        this.procedureTemplateRepository = procedureTemplateRepository;
        this.workflowDefinitionRepository = workflowDefinitionRepository;
    }

    private boolean inUse(Integer id) {
        return !procedureTemplateRepository.findByProcedureTypeIdProcedureType(id).isEmpty()
                || !budgetTemplateRepository.findByProcedureTypeIdProcedureType(id).isEmpty()
                || !procedureRepository.findByFkIdProcedureTypeIdProcedureType(id).isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedureTypeView> findAll() {
        return repository.findAll().stream().map(ProcedureTypeLegacyMapper::toDto).map(ProcedureTypeOpsAdapter::toView).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedureTypeView> searchByName(String name) {
        return repository.findByNameContaining(name).stream()
                .map(ProcedureTypeLegacyMapper::toDto).map(ProcedureTypeOpsAdapter::toView).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProcedureTypeView> findById(Integer id) {
        return repository.findById(id).map(ProcedureTypeLegacyMapper::toDto).map(ProcedureTypeOpsAdapter::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Boolean> isInUse(Integer id) {
        if (!repository.existsById(id)) {
            return Optional.empty();
        }
        return Optional.of(inUse(id));
    }

    @Override
    public SaveResult create(ProcedureTypeView view) {
        DtoProcedureType dto = toDto(view);
        // No outer @Transactional: catching failures into SaveResult.Failed must not mark the
        // Spring TX rollback-only (UnexpectedRollbackException → 500 instead of 400).
        try {
            dto.setEnabled(true);
            if (dto.getVersion() == null) {
                dto.setVersion(0);
            }
            if (dto.getAssociatesProperties() == null) {
                dto.setAssociatesProperties(false);
            }
            ProcedureType entity = new ProcedureType();
            ProcedureTypeLegacyMapper.apply(entity, dto);
            entity = repository.save(entity);
            return new SaveResult.Created(toView(ProcedureTypeLegacyMapper.toDto(entity)));
        } catch (Exception e) {
            return new SaveResult.Failed(e);
        }
    }

    @Override
    public SaveResult update(Integer id, ProcedureTypeView view) {
        DtoProcedureType dto = toDto(view);
        Optional<ProcedureType> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return new SaveResult.NotFound();
        }
        if (inUse(id)) {
            return new SaveResult.InUse(IN_USE_MODIFY_MESSAGE);
        }
        try {
            dto.setIdProcedureType(id);
            ProcedureType entity = existing.get();
            ProcedureTypeLegacyMapper.apply(entity, dto);
            repository.save(entity);
            return new SaveResult.Updated();
        } catch (Exception e) {
            return new SaveResult.Failed(e);
        }
    }

    @Override
    public DeleteResult delete(Integer id) {
        if (!repository.existsById(id)) {
            return new DeleteResult.NotFound();
        }
        if (inUse(id)) {
            return new DeleteResult.InUse(IN_USE_DELETE_MESSAGE);
        }
        try {
            repository.deleteById(id);
            repository.flush();
        } catch (DataIntegrityViolationException referenced) {
            return new DeleteResult.InUse(IN_USE_DELETE_MESSAGE);
        }
        return new DeleteResult.Deleted();
    }

    @Override
    public WorkflowAssignResult assignWorkflow(Integer id, Integer workflowDefinitionId) {
        Optional<ProcedureType> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return new WorkflowAssignResult.NotFound();
        }
        ProcedureType type = existing.get();
        if (workflowDefinitionId == null) {
            type.setWorkflowDefinition(null);
            repository.save(type);
            return new WorkflowAssignResult.Ok(toView(ProcedureTypeLegacyMapper.toDto(type)));
        }
        Optional<WorkflowDefinition> wf = workflowDefinitionRepository.findById(workflowDefinitionId);
        if (wf.isEmpty()) {
            return new WorkflowAssignResult.NotFound();
        }
        if (!wf.get().isActive()) {
            return new WorkflowAssignResult.Inactive();
        }
        type.setWorkflowDefinition(wf.get());
        repository.save(type);
        return new WorkflowAssignResult.Ok(toView(ProcedureTypeLegacyMapper.toDto(type)));
    }
}
