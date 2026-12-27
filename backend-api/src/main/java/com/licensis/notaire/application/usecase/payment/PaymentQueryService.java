package com.licensis.notaire.application.usecase.payment;

import com.licensis.notaire.application.port.in.payment.QueryPaymentsUseCase;
import com.licensis.notaire.application.port.out.payment.PaymentRepositoryPort;
import com.licensis.notaire.domain.payment.PaymentDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Read side of CU47: retrieves registered payments (CU47).
 */
@Service
public class PaymentQueryService implements QueryPaymentsUseCase {

    private final PaymentRepositoryPort payments;

    public PaymentQueryService(PaymentRepositoryPort payments) {
        this.payments = payments;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentDetails> findAll() {
        return payments.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentDetails> findById(Integer paymentId) {
        return payments.findById(paymentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentDetails> findByBudget(Integer budgetId) {
        return payments.findByBudgetId(budgetId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentDetails> findByDateRange(LocalDate startDate, LocalDate endDate) {
        return payments.findByDateRange(startDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public QueryPaymentsUseCase.PageResult findPage(int page, int size, String sort) {
        var pageResult = payments.findPage(page, size, sort);
        return new QueryPaymentsUseCase.PageResult(
                pageResult.content(), pageResult.number(), pageResult.size(), pageResult.totalElements());
    }
}
