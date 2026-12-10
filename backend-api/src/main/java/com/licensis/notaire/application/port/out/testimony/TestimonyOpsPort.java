package com.licensis.notaire.application.port.out.testimony;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.testimony.TestimonyView;

/**
 * Outbound persistence/ops port for testimonies (issue #1783).
 * Returns DTO shapes only so the application layer stays free of entities and Spring Data.
 */
public interface TestimonyOpsPort {

    /** Reason for a 409 on delete (issue #1364). */
    String IN_USE_MESSAGE = "Cannot delete: the testimony has registry movements or issued copies";

    sealed interface SaveResult {
        record Created(TestimonyView dto) implements SaveResult {}

        record Updated() implements SaveResult {}

        record NotFound() implements SaveResult {}

        record StaleVersion() implements SaveResult {}

        /** Caught persistence failure — map with {@code ErrorResponses.createFailed/updateFailed}. */
        record Failed(Exception cause) implements SaveResult {}
    }

    sealed interface DeleteResult {
        record Deleted() implements DeleteResult {}

        record NotFound() implements DeleteResult {}

        record InUse(String message) implements DeleteResult {}

        record Conflict(String message) implements DeleteResult {}
    }

    List<TestimonyView> findAll();

    Optional<TestimonyView> findById(Integer id);

    SaveResult create(TestimonyView dto);

    SaveResult update(Integer id, TestimonyView dto);

    DeleteResult delete(Integer id);

    TestimonyView generate(Integer idDeed);

    TestimonyView verify(Integer id, boolean flagged, String notes);
}
