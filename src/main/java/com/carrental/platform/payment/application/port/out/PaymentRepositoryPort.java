package com.carrental.platform.payment.application.port.out;

import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepositoryPort {

    Payment save(Payment payment);

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByBookingId(UUID bookingId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    PageResult<Payment> findAll(PageQuery query);

    boolean deleteById(UUID id);
}