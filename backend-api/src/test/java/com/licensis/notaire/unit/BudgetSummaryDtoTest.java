package com.licensis.notaire.unit;


import com.licensis.notaire.adapter.in.web.payment.PaymentWebMapper;
import com.licensis.notaire.application.port.in.payment.QueryPaymentsUseCase;
import com.licensis.notaire.application.port.out.payment.BudgetDescriptor;
import com.licensis.notaire.application.port.out.payment.BudgetLookupPort;
import com.licensis.notaire.application.usecase.payment.BudgetSummaryService;
import com.licensis.notaire.domain.payment.BudgetCharges;
import com.licensis.notaire.domain.payment.ChargeLine;
import com.licensis.notaire.domain.payment.PaymentDetails;
import com.licensis.notaire.dto.DtoBudgetSummary;
import com.licensis.notaire.testing.RequirementCoverage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * CU47 financial summary as exposed on the wire.
 *
 * <p>Formerly {@code BudgetResumenServiceTest}: same expectations, now pinned on
 * {@link BudgetSummaryService} plus the inbound-adapter mapping to
 * {@link DtoBudgetSummary}, which is what the REST client actually sees.
 */
@RequirementCoverage({"CU47"})
@DisplayName("Budget summary DTO tests")
@ExtendWith(MockitoExtension.class)
class BudgetSummaryDtoTest {

    private static final int BUDGET_ID = 10;
    private static final int BUDGET_NUMBER = 100;

    @Mock
    private BudgetLookupPort budgets;

    @Mock
    private QueryPaymentsUseCase paymentQueries;

    @InjectMocks
    private BudgetSummaryService budgetSummaryService;

    private BudgetDescriptor descriptor;

    @BeforeEach
    void setUp() {
        descriptor = new BudgetDescriptor(BUDGET_ID, BUDGET_NUMBER, 1, 500, "Management Test");
    }

    private PaymentDetails paymentOf(Integer idPayment, java.math.BigDecimal amount) {
        return new PaymentDetails(idPayment, BUDGET_ID, amount, LocalDate.now(), null, null);
    }

    private static BudgetCharges chargesOf(String total) {
        return new BudgetCharges(List.of(ChargeLine.charge(new java.math.BigDecimal(total), null)), null,
                java.math.BigDecimal.ZERO);
    }

    private DtoBudgetSummary summaryOf(Integer budgetId) {
        return PaymentWebMapper.toDto(budgetSummaryService.summary(budgetId));
    }

    @Nested
    @DisplayName("Financial summary of a budget")
    class SummaryTests {

        @Test
        @DisplayName("Budget without payments shows a balance equal to the total and an empty list")
        void shouldReturnFullBalanceWhenNoPayments() {
            when(budgets.findDescriptor(BUDGET_ID)).thenReturn(Optional.of(descriptor));
            when(budgets.findCharges(BUDGET_ID)).thenReturn(Optional.of(chargesOf("5000.00")));
            when(paymentQueries.findByBudget(BUDGET_ID)).thenReturn(List.of());

            DtoBudgetSummary summary = summaryOf(BUDGET_ID);

            assertThat(summary.pendingBalance()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
            assertThat(summary.total()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
            assertThat(summary.payments()).isEmpty();
            assertThat(summary.idManagement()).isEqualTo(1);
            assertThat(summary.numberManagement()).isEqualTo(500);
            assertThat(summary.managementHeading()).isEqualTo("Management Test");
        }

        @Test
        @DisplayName("Budget with one payment reduces the balance and includes that payment in the list")
        void shouldReturnReducedBalanceWithOnePayment() {
            when(budgets.findDescriptor(BUDGET_ID)).thenReturn(Optional.of(descriptor));
            when(budgets.findCharges(BUDGET_ID)).thenReturn(Optional.of(chargesOf("5000.00")));
            when(paymentQueries.findByBudget(BUDGET_ID)).thenReturn(List.of(paymentOf(1, new java.math.BigDecimal("2000.00"))));

            DtoBudgetSummary summary = summaryOf(BUDGET_ID);

            assertThat(summary.pendingBalance()).isEqualByComparingTo(new java.math.BigDecimal("3000.00"));
            assertThat(summary.total()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
            assertThat(summary.payments()).hasSize(1);
            assertThat(summary.payments().get(0).idPayment()).isEqualTo(1);
            assertThat(summary.payments().get(0).amount()).isEqualByComparingTo(new java.math.BigDecimal("2000.00"));
            assertThat(summary.payments().get(0).idBudget()).isEqualTo(BUDGET_ID);
        }

        @Test
        @DisplayName("Budget with multiple payments shows the net balance and every payment")
        void shouldReturnNetBalanceWithMultiplePayments() {
            when(budgets.findDescriptor(BUDGET_ID)).thenReturn(Optional.of(descriptor));
            when(budgets.findCharges(BUDGET_ID)).thenReturn(Optional.of(chargesOf("5000.00")));
            when(paymentQueries.findByBudget(BUDGET_ID))
                    .thenReturn(List.of(paymentOf(1, new java.math.BigDecimal("2000.00")), paymentOf(2, new java.math.BigDecimal("1000.00"))));

            DtoBudgetSummary summary = summaryOf(BUDGET_ID);

            assertThat(summary.pendingBalance()).isEqualByComparingTo(new java.math.BigDecimal("2000.00"));
            assertThat(summary.total()).isEqualByComparingTo(new java.math.BigDecimal("5000.00"));
            assertThat(summary.payments()).hasSize(2);
        }

        @Test
        @DisplayName("Should throw exception when budget does not exist")
        void shouldThrowExceptionWhenBudgetNotFound() {
            when(budgets.findDescriptor(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> summaryOf(999))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Budget not found");
        }
    }
}
