package com.licensis.notaire.application.port.in.management;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.licensis.notaire.application.port.out.management.ManagementOpsPort.CompleteCaseView;
import com.licensis.notaire.application.port.out.management.ManagementOpsPort.ManagementView;
import com.licensis.notaire.application.port.out.management.ManagementOpsPort.PageResult;
import com.licensis.notaire.domain.history.HistorySummaryView;
import com.licensis.notaire.domain.management.ManagementCaseSummaryView;
import com.licensis.notaire.domain.management.ManagementFinancialSummaryView;
import com.licensis.notaire.domain.management.ManagementSummaryView;

/**
 * Read-side inbound port for deed managements (issue #1772).
 */
public interface QueryManagementsUseCase {

    PageResult findAll(int page, int size, String sort);

    Optional<ManagementSummaryView> findById(Integer id);

    Optional<ManagementSummaryView> findByNumber(int number);

    List<ManagementView> findByClientPersonId(Integer idPerson);

    Optional<HistorySummaryView> findCurrentStatus(Integer id);

    Optional<CompleteCaseView> findCompleteCase(Integer id);

    Optional<List<HistorySummaryView>> findHistory(Integer id);

    /** Lightweight status name for transition HTTP mapping. */
    Optional<String> findCurrentStatusName(Integer id);

    ManagementCaseSummaryView getCaseSummary(Integer id);

    ManagementFinancialSummaryView getFinancialSummary(Integer id);

    BigDecimal calculatePendingBalance(Integer id);
}
