package com.carrental.platform.payment.application.port.out;

import com.carrental.platform.payment.domain.model.Payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepositoryPort {

    Payment save(Payment payment);

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByBookingId(UUID bookingId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    List<Payment> findAll();

    boolean deleteById(UUID id);
}