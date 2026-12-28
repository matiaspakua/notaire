package com.licensis.notaire.unit;


import com.licensis.notaire.dto.DtoManagementFinancialSummary;
import com.licensis.notaire.business.Budget;
import com.licensis.notaire.business.Procedure;
import com.licensis.notaire.repository.ProcedureRepository;
import com.licensis.notaire.adapter.out.persistence.management.ManagementArchiveDebtService;
import com.licensis.notaire.adapter.out.persistence.management.ManagementFinancialSummaryService;
import com.licensis.notaire.application.port.in.payment.QueryPaymentsUseCase;
import com.licensis.notaire.application.port.out.payment.BudgetLookupPort;
import com.licensis.notaire.domain.payment.BudgetCharges;
import com.licensis.notaire.domain.payment.PaymentDetails;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@RequirementCoverage({"CU47", "CU02"})
@DisplayName("ManagementFinancialSummaryService tests")
@ExtendWith(MockitoExtension.class)
class ManagementFinancialSummaryServiceTest {

    @Mock
    private ProcedureRepository procedureRepository;

    @Mock
    private BudgetLookupPort budgets;

    @Mock
    private QueryPaymentsUseCase paymentQueries;

    @Mock
    private ManagementArchiveDebtService managementArchiveDebtService;

    @InjectMocks
    private ManagementFinancialSummaryService financialSummaryService;

    private static Procedure procedureFor(Integer idBudget) {
        Budget budget = new Budget();
        budget.setIdBudget(idBudget);
        Procedure procedure = new Procedure();
        procedure.setFkIdBudget(budget);
        return procedure;
    }

    private static PaymentDetails paymentOf(java.math.BigDecimal amount) {
        return new PaymentDetails(null, null, amount, LocalDate.now(), null, null);
    }

    @Nested
    @DisplayName("Financial summary of a management")
    class SummaryTests {

        @Test
        @DisplayName("Management with one procedure and budget aggregates its total, collected amount, and balance")
        void shouldSummarizeSingleProcedureManagement() {
            when(managementArchiveDebtService.calculatePendingBalance(1)).thenReturn(new java.math.BigDecimal("3000.00"));
            when(procedureRepository.findByFkIdManagementIdManagement(1)).thenReturn(List.of(procedureFor(10)));
            when(budgets.findCharges(10)).thenReturn(java.util.Optional.of(
                    new BudgetCharges(List.of(), new java.math.BigDecimal("5000.00"), java.math.BigDecimal.ZERO)));
            when(paymentQueries.findByBudget(10)).thenReturn(List.of(paymentOf(new java.math.BigDecimal("2000.00"))));

            DtoManagementFinancialSummary summary = financialSummaryService.getSummary(1);

            assertThat(summary.idManagement()).isEqualTo(1);
            assertThat(summary.totalBudgeted()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
            assertThat(summary.totalCollected()).isEqualByComparingTo(new java.math.BigDecimal("2000.00"));
            assertThat(summary.pendingBalance()).isEqualByComparingTo(new java.math.BigDecimal("3000.00"));
        }

        @Test
        @DisplayName("Management with multiple procedures and budgets sums the totals of each one")
        void shouldAggregateMultipleProcedures() {
            when(managementArchiveDebtService.calculatePendingBalance(1)).thenReturn(new java.math.BigDecimal("4500.00"));
            when(procedureRepository.findByFkIdManagementIdManagement(1))
                    .thenReturn(List.of(procedureFor(10), procedureFor(20)));
            when(budgets.findCharges(10)).thenReturn(java.util.Optional.of(
                    new BudgetCharges(List.of(), new java.math.BigDecimal("5000.00"), java.math.BigDecimal.ZERO)));
            when(paymentQueries.findByBudget(10)).thenReturn(List.of(paymentOf(new java.math.BigDecimal("2000.00"))));
            when(budgets.findCharges(20)).thenReturn(java.util.Optional.of(
                    new BudgetCharges(List.of(), new java.math.BigDecimal("2500.00"), java.math.BigDecimal.ZERO)));
            when(paymentQueries.findByBudget(20)).thenReturn(List.of(paymentOf(new java.math.BigDecimal("1000.00"))));

            DtoManagementFinancialSummary summary = financialSummaryService.getSummary(1);

            assertThat(summary.totalBudgeted()).isEqualByComparingTo(new java.math.BigDecimal("7500.00"));
            assertThat(summary.totalCollected()).isEqualByComparingTo(new java.math.BigDecimal("3000.00"));
            assertThat(summary.pendingBalance()).isEqualByComparingTo(new java.math.BigDecimal("4500.00"));
        }

        @Test
        @DisplayName("Management without recorded payments returns a collected amount of zero")
        void shouldReturnZeroCollectedWhenNoPayments() {
            when(managementArchiveDebtService.calculatePendingBalance(1)).thenReturn(new java.math.BigDecimal("5000.00"));
            when(procedureRepository.findByFkIdManagementIdManagement(1)).thenReturn(List.of(procedureFor(10)));
            when(budgets.findCharges(10)).thenReturn(java.util.Optional.of(
                    new BudgetCharges(List.of(), new java.math.BigDecimal("5000.00"), java.math.BigDecimal.ZERO)));
            when(paymentQueries.findByBudget(10)).thenReturn(List.of());

            DtoManagementFinancialSummary summary = financialSummaryService.getSummary(1);

            assertThat(summary.totalCollected()).isEqualByComparingTo(new java.math.BigDecimal("0.00"));
            assertThat(summary.totalBudgeted()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
        }

        @Test
        @DisplayName("Should throw exception when management does not exist")
        void shouldThrowExceptionWhenManagementNotFound() {
            when(managementArchiveDebtService.calculatePendingBalance(999))
                    .thenThrow(new IllegalArgumentException("Management not found with ID: 999"));

            assertThatThrownBy(() -> financialSummaryService.getSummary(999))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Management not found");
        }
    }
}
