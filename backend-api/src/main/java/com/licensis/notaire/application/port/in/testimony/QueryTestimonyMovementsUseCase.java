package com.licensis.notaire.application.port.in.testimony;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.application.port.out.testimony.TestimonyMovementOpsPort.PageResult;
import com.licensis.notaire.domain.testimony.TestimonyMovementView;

/**
 * Read-side inbound port for testimony movements (issue #1787).
 */
public interface QueryTestimonyMovementsUseCase {

    List<TestimonyMovementView> findAll();

    PageResult findPage(int page, int size, String sort);

    Optional<TestimonyMovementView> findById(Integer id);
}
