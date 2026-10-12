package com.carrental.platform.payment.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Remboursement confirmé par le prestataire. {@code amount} est le montant remboursé
 * (il peut être inférieur au montant payé si la politique de remboursement le prévoit).
 */
public record PaymentRefundedEvent(
        UUID paymentId,
        UUID reference,
        UUID payerId,
        BigDecimal amount,
        String currency
) {}
