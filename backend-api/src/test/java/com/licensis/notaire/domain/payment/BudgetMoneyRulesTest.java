package com.licensis.notaire.domain.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The four money rules, without a framework. Every status pair for the agreed
 * lock, and generated amounts with a fixed seed for the limits. Issue #2616.
 * The production type is resolved at runtime so this class compiles before
 * {@code BudgetMoneyRules} exists; a missing type is a failed test.
 */
@DisplayName("Budget money rules (#2616)")
class BudgetMoneyRulesTest {

    private static final List<String> STATUSES = List.of(
            "BORRADOR", "PENDIENTE", "APROBADO", "RECHAZADO", "FACTURADO");

    private static Class<?> rules;

    @BeforeAll
    static void loadRules() throws ClassNotFoundException {
        rules = Class.forName("com.licensis.notaire.domain.payment.BudgetMoneyRules");
    }

    @ParameterizedTest
    @CsvSource({
            "BORRADOR,BORRADOR,false",
            "PENDIENTE,PENDIENTE,false",
            "APROBADO,APROBADO,true",
            "FACTURADO,FACTURADO,true",
            "APROBADO,PENDIENTE,false",
            "FACTURADO,BORRADOR,false",
            "PENDIENTE,APROBADO,false",
            "RECHAZADO,RECHAZADO,false"
    })
    @DisplayName("agreedLockHoldsOnlyWhenTheBudgetIsAgreedBeforeAndAfter")
    void agreedLockHoldsOnlyWhenTheBudgetIsAgreedBeforeAndAfter(String before, String after, boolean locked)
            throws Exception {
        assertThat(itemsAreFixed(before, after)).isEqualTo(locked);
    }

    @Test
    @DisplayName("everyStatusPairAgreesWithTheAgreedLock")
    void everyStatusPairAgreesWithTheAgreedLock() throws Exception {
        for (String before : STATUSES) {
            for (String after : STATUSES) {
                boolean agreedBefore = before.equals("APROBADO") || before.equals("FACTURADO");
                boolean agreedAfter = after.equals("APROBADO") || after.equals("FACTURADO");
                assertThat(itemsAreFixed(before, after))
                        .as("%s -> %s", before, after)
                        .isEqualTo(agreedBefore && agreedAfter);
            }
        }
    }

    @Test
    @DisplayName("paymentLimitIncludesZeroAndOneCentEitherSide")
    void paymentLimitIncludesZeroAndOneCentEitherSide() throws Exception {
        BigDecimal total = new BigDecimal("100.00");
        assertThat(paymentFits(total, BigDecimal.ZERO, new BigDecimal("100.00"))).isTrue();
        assertThat(paymentFits(total, BigDecimal.ZERO, new BigDecimal("100.01"))).isFalse();
        assertThat(paymentFits(total, new BigDecimal("99.99"), new BigDecimal("0.01"))).isTrue();
        assertThat(paymentFits(total, new BigDecimal("99.99"), new BigDecimal("0.02"))).isFalse();
        assertThat(editFits(total, new BigDecimal("100.00"), new BigDecimal("100.00"),
                new BigDecimal("100.00"))).isTrue();
        assertThat(editFits(total, new BigDecimal("150.00"), new BigDecimal("150.00"),
                new BigDecimal("140.00"))).isTrue();
        assertThat(editFits(total, new BigDecimal("150.00"), new BigDecimal("150.00"),
                new BigDecimal("150.01"))).isFalse();
    }

    @Test
    @DisplayName("generatedAmountsNeverAcceptAPaidSumAboveTheTotal")
    void generatedAmountsNeverAcceptAPaidSumAboveTheTotal() throws Exception {
        Random random = new Random(2616);
        for (int i = 0; i < 200; i++) {
            BigDecimal total = BigDecimal.valueOf(random.nextInt(10_000), 2);
            BigDecimal paid = BigDecimal.valueOf(random.nextInt(12_000), 2);
            BigDecimal amount = BigDecimal.valueOf(random.nextInt(5_000) + 1, 2);
            boolean fits = paymentFits(total, paid, amount);
            assertThat(fits).isEqualTo(paid.add(amount).compareTo(total) <= 0
                    || paid.compareTo(total) > 0 && amount.signum() < 0);
            if (fits && paid.compareTo(total) <= 0) {
                assertThat(paid.add(amount)).isLessThanOrEqualTo(total);
            }
        }
    }

    @Test
    @DisplayName("totalBelowPaidIsRefusedAndARaiseIsAccepted")
    void totalBelowPaidIsRefusedAndARaiseIsAccepted() throws Exception {
        assertThat(totalFitsPaid(new BigDecimal("700"), new BigDecimal("800"))).isFalse();
        assertThat(totalFitsPaid(new BigDecimal("800"), new BigDecimal("800"))).isTrue();
        assertThat(totalFitsPaid(new BigDecimal("900"), new BigDecimal("800"))).isTrue();
    }

    private static boolean itemsAreFixed(String before, String after) throws Exception {
        Method method = rules.getMethod("itemsAreFixed", String.class, String.class);
        return (Boolean) method.invoke(null, before, after);
    }

    private static boolean paymentFits(BigDecimal total, BigDecimal paid, BigDecimal amount) throws Exception {
        Method method = rules.getMethod("paymentFits", BigDecimal.class, BigDecimal.class, BigDecimal.class);
        return (Boolean) method.invoke(null, total, paid, amount);
    }

    private static boolean editFits(BigDecimal total, BigDecimal paid, BigDecimal oldAmount, BigDecimal newAmount)
            throws Exception {
        Method method = rules.getMethod("editFits", BigDecimal.class, BigDecimal.class, BigDecimal.class,
                BigDecimal.class);
        return (Boolean) method.invoke(null, total, paid, oldAmount, newAmount);
    }

    private static boolean totalFitsPaid(BigDecimal total, BigDecimal paid) throws Exception {
        Method method = rules.getMethod("totalFitsPaid", BigDecimal.class, BigDecimal.class);
        return (Boolean) method.invoke(null, total, paid);
    }
}
