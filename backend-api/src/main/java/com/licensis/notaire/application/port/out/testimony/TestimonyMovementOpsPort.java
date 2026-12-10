package com.licensis.notaire.application.port.out.testimony;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.application.usecase.testimony.TestimonyReentry;
import com.licensis.notaire.domain.testimony.TestimonyMovementView;

/**
 * Outbound persistence/ops port for testimony movements (issue #1787).
 * Returns DTO shapes only so the application layer stays free of entities and Spring Data.
 */
public interface TestimonyMovementOpsPort {

    sealed interface SaveResult {
        record Created(TestimonyMovementView dto) implements SaveResult {}

        record Updated() implements SaveResult {}

        record NotFound() implements SaveResult {}

        record StaleVersion() implements SaveResult {}

        /** Caught persistence failure — map with {@code ErrorResponses.createFailed/updateFailed}. */
        record Failed(Exception cause) implements SaveResult {}
    }

    sealed interface DeleteResult {
        record Deleted() implements DeleteResult {}

        record NotFound() implements DeleteResult {}

        record Conflict(String message) implements DeleteResult {}
    }

    List<TestimonyMovementView> findAll();

    record PageResult(java.util.List<TestimonyMovementView> content, long totalElements) {}

    PageResult findPage(int page, int size, String sort);

    Optional<TestimonyMovementView> findById(Integer id);

    SaveResult create(TestimonyMovementView dto);

    SaveResult update(Integer id, TestimonyMovementView dto);

    DeleteResult delete(Integer id);

    TestimonyMovementView registerEntry(Integer idTestimony);

    TestimonyMovementView registerInscription(Integer idTestimony);

    TestimonyMovementView withdraw(Integer idTestimony, int cardNumber);

    TestimonyMovementView reenter(Integer idTestimony, TestimonyReentry reentry);
}
