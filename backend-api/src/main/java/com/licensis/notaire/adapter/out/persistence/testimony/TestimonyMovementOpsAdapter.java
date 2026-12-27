package com.licensis.notaire.adapter.out.persistence.testimony;

import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.licensis.notaire.application.port.out.testimony.TestimonyMovementOpsPort;
import com.licensis.notaire.application.usecase.testimony.TestimonyReentry;
import com.licensis.notaire.business.TestimonyMovement;
import com.licensis.notaire.domain.testimony.TestimonyMovementView;
import com.licensis.notaire.dto.DtoTestimonyMovement;
import com.licensis.notaire.repository.TestimonyMovementRepository;

/**
 * Persistence/ops adapter for testimony movements. Holds repository access previously on
 * {@code TestimonyMovementController} and delegates the CU11/CU12/CU44 circuit to
 * {@link TestimonyMovementService} (issue #1787).
 */
@Component
public class TestimonyMovementOpsAdapter implements TestimonyMovementOpsPort {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    static DtoTestimonyMovement toDto(TestimonyMovementView view) {
        return JSON.convertValue(view, DtoTestimonyMovement.class);
    }

    static TestimonyMovementView toView(DtoTestimonyMovement dto) {
        return JSON.convertValue(dto, TestimonyMovementView.class);
    }

    private static final String DELETE_CONFLICT =
            "Cannot delete: the testimony movement is referenced by other records.";

    private final TestimonyMovementRepository repository;
    private final TestimonyMovementService testimonyMovementService;

    public TestimonyMovementOpsAdapter(
            TestimonyMovementRepository repository, TestimonyMovementService testimonyMovementService) {
        this.repository = repository;
        this.testimonyMovementService = testimonyMovementService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TestimonyMovementView> findAll() {
        return repository.findAll().stream().map(TestimonyMovementLegacyMapper::toDto)
                .map(TestimonyMovementOpsAdapter::toView).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult findPage(int page, int size, String sort) {
        var result = repository.findAll(PageRequest.of(Math.max(page, 0), Math.max(size, 1), MovementPageSort.of(sort)));
        return new PageResult(result.getContent().stream().map(TestimonyMovementLegacyMapper::toDto)
                .map(TestimonyMovementOpsAdapter::toView).toList(),
                result.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TestimonyMovementView> findById(Integer id) {
        return repository.findById(id).map(TestimonyMovementLegacyMapper::toDto).map(TestimonyMovementOpsAdapter::toView);
    }

    @Override
    public SaveResult create(TestimonyMovementView view) {
        DtoTestimonyMovement dto = toDto(view);
        // No outer @Transactional: catching constraint failures into SaveResult.Failed must not
        // mark the Spring TX rollback-only (UnexpectedRollbackException → 500 instead of 400).
        try {
            TestimonyMovement entity = new TestimonyMovement();
            TestimonyMovementLegacyMapper.apply(entity, dto);
            entity = repository.save(entity);
            return new SaveResult.Created(toView(TestimonyMovementLegacyMapper.toDto(entity)));
        } catch (Exception e) {
            return new SaveResult.Failed(e);
        }
    }

    @Override
    public SaveResult update(Integer id, TestimonyMovementView view) {
        DtoTestimonyMovement dto = toDto(view);
        Optional<TestimonyMovement> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return new SaveResult.NotFound();
        }
        TestimonyMovement entity = existing.get();
        if (entity.getVersion() != dto.getVersion()) {
            return new SaveResult.StaleVersion();
        }
        try {
            dto.setIdTestimonyMovement(id);
        TestimonyMovementLegacyMapper.apply(entity, dto);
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
        try {
            repository.deleteById(id);
            return new DeleteResult.Deleted();
        } catch (Exception e) {
            return new DeleteResult.Conflict(DELETE_CONFLICT);
        }
    }

    @Override
    public TestimonyMovementView registerEntry(Integer idTestimony) {
        return toView(TestimonyMovementLegacyMapper.toDto(testimonyMovementService.registerEntry(idTestimony)));
    }

    @Override
    public TestimonyMovementView registerInscription(Integer idTestimony) {
        return toView(TestimonyMovementLegacyMapper.toDto(testimonyMovementService.registerInscription(idTestimony)));
    }

    @Override
    public TestimonyMovementView withdraw(Integer idTestimony, int cardNumber) {
        return toView(TestimonyMovementLegacyMapper.toDto(testimonyMovementService.withdraw(idTestimony, cardNumber)));
    }

    @Override
    public TestimonyMovementView reenter(Integer idTestimony, TestimonyReentry reentry) {
        return toView(TestimonyMovementLegacyMapper.toDto(testimonyMovementService.reenter(idTestimony, reentry)));
    }
}
