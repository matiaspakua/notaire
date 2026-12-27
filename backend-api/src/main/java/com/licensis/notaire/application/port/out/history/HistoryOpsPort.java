package com.licensis.notaire.application.port.out.history;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.history.HistorySummaryView;

/**
 * Outbound persistence/ops port for management history (issue #1775).
 * Returns DTO/view shapes only so the application layer stays free of entities and Spring Data.
 */
public interface HistoryOpsPort {

    record HistoryCommand(LocalDate date, String notes, Integer managementStatusId, Integer managementId) {}

    record PageResult(List<HistorySummaryView> content, int number, int size, long totalElements) {}

    sealed interface SaveResult {
        record Created(HistorySummaryView summary) implements SaveResult {}

        record Updated() implements SaveResult {}

        record BadRequest() implements SaveResult {}

        record NotFound() implements SaveResult {}

        record ServerError() implements SaveResult {}
    }

    sealed interface DeleteResult {
        record Deleted() implements DeleteResult {}

        record NotFound() implements DeleteResult {}

        record Conflict() implements DeleteResult {}
    }

    PageResult findAll(int page, int size, String sort);

    Optional<HistorySummaryView> findById(Integer id);

    List<HistorySummaryView> findByManagementId(Integer idManagement);

    SaveResult create(HistoryCommand command);

    SaveResult update(Integer id, HistoryCommand command);

    DeleteResult delete(Integer id);
}
