package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Les fonds ont été réellement débités.
 */
public record PaymentCapturedEvent(
        UUID paymentId,
        UUID reference,
        UUID payerId,
        BigDecimal amount,
        String currency
) {}
