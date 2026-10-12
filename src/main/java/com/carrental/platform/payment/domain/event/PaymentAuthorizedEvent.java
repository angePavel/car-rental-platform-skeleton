package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Empreinte posée : les fonds sont bloqués sur la carte du payeur, rien n'est encore débité.
 */
public record PaymentAuthorizedEvent(
        UUID paymentId,
        UUID reference,
        UUID payerId,
        BigDecimal amount,
        String currency
) {}
