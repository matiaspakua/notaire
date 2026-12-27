package com.licensis.notaire.application.usecase.payment;

import com.licensis.notaire.application.port.out.payment.NewPayment;
import com.licensis.notaire.application.port.out.payment.PaymentChanges;
import com.licensis.notaire.application.port.out.payment.PaymentRepositoryPort;
import com.licensis.notaire.domain.payment.Money;
import com.licensis.notaire.domain.payment.PaymentDetails;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory fake of {@link PaymentRepositoryPort} used to unit test the payment use
 * cases without Spring, JPA or Mockito.
 *
 * <p>Having a second implementation of the port alongside the JPA one is deliberate:
 * it validates that the port design is implementation-agnostic.
 */
class InMemoryPaymentRepository implements PaymentRepositoryPort {

    private final Map<Integer, PaymentDetails> stored = new LinkedHashMap<>();
    private int nextId = 1;

    /** Seeds a payment without going through the use cases. */
    PaymentDetails given(PaymentDetails payment) {
        Integer id = payment.id() != null ? payment.id() : nextId++;
        PaymentDetails withId = new PaymentDetails(
                id, payment.budgetId(), payment.amount(), payment.date(),
                payment.paymentMethod(), payment.notes());
        stored.put(id, withId);
        return withId;
    }

    @Override
    public List<PaymentDetails> findAll() {
        return List.copyOf(stored.values());
    }

    @Override
    public PaymentRepositoryPort.PageResult findPage(int page, int size, String sort) {
        List<PaymentDetails> all = new ArrayList<>(stored.values());
        all.sort((left, right) -> Integer.compare(
                right.id() == null ? 0 : right.id(),
                left.id() == null ? 0 : left.id()));
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PaymentRepositoryPort.PageResult(List.copyOf(all.subList(from, to)), page, size, all.size());
    }

    @Override
    public Optional<PaymentDetails> findById(Integer paymentId) {
        return Optional.ofNullable(stored.get(paymentId));
    }

    @Override
    public List<PaymentDetails> findByBudgetId(Integer budgetId) {
        return stored.values().stream()
                .filter(payment -> java.util.Objects.equals(payment.budgetId(), budgetId))
                .toList();
    }

    @Override
    public List<PaymentDetails> findByDateRange(LocalDate startDate, LocalDate endDate) {
        return stored.values().stream()
                .filter(payment -> payment.date() != null)
                .filter(payment -> !payment.date().isBefore(startDate) && !payment.date().isAfter(endDate))
                .toList();
    }

    @Override
    public BigDecimal sumAmountByBudgetId(Integer budgetId) {
        List<PaymentDetails> forBudget = findByBudgetId(budgetId);
        if (forBudget.isEmpty()) {
            return null;
        }
        BigDecimal sum = Money.zero();
        for (PaymentDetails payment : forBudget) {
            sum = Money.of(sum.add(Money.nullToZero(payment.amount())));
        }
        return sum;
    }

    @Override
    public boolean existsById(Integer paymentId) {
        return stored.containsKey(paymentId);
    }

    @Override
    public void deleteById(Integer paymentId) {
        stored.remove(paymentId);
    }

    @Override
    public PaymentDetails register(NewPayment payment) {
        int id = nextId++;
        PaymentDetails created = new PaymentDetails(
                id, payment.budgetId(), payment.amount(), payment.date(),
                payment.paymentMethod(), payment.notes());
        stored.put(id, created);
        return created;
    }

    @Override
    public PaymentDetails applyChanges(Integer paymentId, PaymentChanges changes) {
        PaymentDetails current = stored.get(paymentId);
        if (current == null) {
            throw new IllegalArgumentException("Payment not found with ID: " + paymentId);
        }
        PaymentDetails updated = new PaymentDetails(
                current.id(),
                current.budgetId(),
                changes.amount() != null ? changes.amount() : current.amount(),
                changes.date() != null ? changes.date() : current.date(),
                changes.paymentMethod() != null ? changes.paymentMethod() : current.paymentMethod(),
                changes.notes() != null ? changes.notes() : current.notes());
        stored.put(paymentId, updated);
        return updated;
    }

    List<PaymentDetails> all() {
        return new ArrayList<>(stored.values());
    }
}
