package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Une page de paiement a été ouverte : le payeur doit la régler avant {@code expiresAt}.
 */
public record PaymentRequestedEvent(
        UUID paymentId,
        UUID reference,
        UUID payerId,
        BigDecimal amount,
        String currency,
        URI checkoutUrl,
        Instant expiresAt
) {}
