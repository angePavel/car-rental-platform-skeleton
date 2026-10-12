package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.PaymentQueryUseCase;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentQueryService implements PaymentQueryUseCase {

    private final PaymentRepositoryPort repository;

    public PaymentQueryService(PaymentRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByReference(UUID reference) {
        return repository.findByReference(reference);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Payment> findAll(PageQuery query) {
        return repository.findAll(query);
    }
}
