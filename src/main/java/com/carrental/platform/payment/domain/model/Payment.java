package com.carrental.platform.payment.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record Payment(
        UUID id,
        UUID bookingId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String transactionId,
        String idempotencyKey
) {

    // ================================================================
    // Méthodes métier
    // ================================================================

    public boolean isSuccessful() {
        return this.status == PaymentStatus.SUCCESS;
    }

    public boolean isFailed() {
        return this.status == PaymentStatus.FAILED;
    }

    public boolean isRefundable() {
        return this.status == PaymentStatus.SUCCESS;
    }

    public boolean hasValidAmount() {
        return this.amount != null && this.amount.signum() > 0;
    }

    // ================================================================
    // Transition d'état
    // ================================================================

    public Payment withStatus(PaymentStatus newStatus) {
        return new Payment(id, bookingId, amount, currency, newStatus, transactionId, idempotencyKey);
    }

    public Payment markAsSucceeded(String externalTransactionId) {
        return new Payment(id, bookingId, amount, currency,
                PaymentStatus.SUCCESS, externalTransactionId, idempotencyKey);
    }

    public Payment markAsFailed() {
        return new Payment(id, bookingId, amount, currency,
                PaymentStatus.FAILED, transactionId, idempotencyKey);
    }

    public Payment markAsRefunded() {
        return new Payment(id, bookingId, amount, currency,
                PaymentStatus.REFUNDED, transactionId, idempotencyKey);
    }
}