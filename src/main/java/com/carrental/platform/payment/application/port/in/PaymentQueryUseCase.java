package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface PaymentQueryUseCase {

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByBookingId(UUID bookingId);

    PageResult<Payment> findAll(PageQuery query);
}