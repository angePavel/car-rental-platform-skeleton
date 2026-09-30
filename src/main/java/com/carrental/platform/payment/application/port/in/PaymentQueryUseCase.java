package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.payment.domain.model.Payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentQueryUseCase {

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByBookingId(UUID bookingId);

    List<Payment> findAll();
}