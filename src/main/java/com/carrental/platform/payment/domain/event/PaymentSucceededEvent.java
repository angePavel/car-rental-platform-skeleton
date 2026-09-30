package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentSucceededEvent(
        UUID paymentId,
        UUID bookingId,
        UUID payerId,
        BigDecimal amount,
        String currency,
        String transactionId
) {}