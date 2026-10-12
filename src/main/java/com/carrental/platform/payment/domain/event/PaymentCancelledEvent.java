package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Paiement annulé : page expirée ou fermée avant paiement, ou empreinte libérée.
 * La {@code reason} dit lequel (et si des fonds avaient été bloqués).
 */
public record PaymentCancelledEvent(
        UUID paymentId,
        UUID reference,
        UUID payerId,
        BigDecimal amount,
        String currency,
        PaymentCancellationReason reason
) {}
