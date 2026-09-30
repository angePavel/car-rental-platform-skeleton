package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentFailedEvent(
        UUID paymentId,
        UUID bookingId,
        UUID payerId,
        BigDecimal amount,
        String reason
) {}