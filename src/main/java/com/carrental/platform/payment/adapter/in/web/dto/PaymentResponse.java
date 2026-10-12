package com.carrental.platform.payment.adapter.in.web.dto;

import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.model.PaymentStatus;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * ⚠️ N'expose pas les identifiants internes du prestataire : le client n'en a pas besoin.
 *
 * @param checkoutUrl renseignée tant que le paiement attend le client, null ensuite
 */
public record PaymentResponse(
        UUID id,
        UUID reference,
        UUID payerId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        PaymentCancellationReason cancellationReason,
        BigDecimal refundedAmount,
        URI checkoutUrl,
        Instant expiresAt,
        Instant createdAt
) {}
