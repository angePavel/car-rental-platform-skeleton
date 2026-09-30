package com.carrental.platform.payment.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

public class PaymentFailedException extends DomainException {

    public PaymentFailedException(String reason) {
        super("Échec du paiement : " + reason);
    }
}