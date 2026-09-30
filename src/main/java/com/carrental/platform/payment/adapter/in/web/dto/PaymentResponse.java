package com.carrental.platform.payment.adapter.in.web.dto;

import com.carrental.platform.payment.domain.model.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID bookingId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String transactionId
) {}