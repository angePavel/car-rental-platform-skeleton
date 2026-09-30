package com.carrental.platform.payment.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class PaymentNotFoundException extends DomainException {
    private final UUID paymentId;

    public PaymentNotFoundException(UUID paymentId) {
        super("Aucun paiement trouvé avec l'ID : " + paymentId);
        this.paymentId = paymentId;
    }

    public UUID getPaymentId() { return paymentId; }
}