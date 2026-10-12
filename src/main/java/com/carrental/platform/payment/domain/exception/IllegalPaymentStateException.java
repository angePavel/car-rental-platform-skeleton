package com.carrental.platform.payment.domain.exception;

import com.carrental.platform.payment.domain.model.PaymentStatus;
import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

/**
 * Transition interdite par la machine à états du paiement
 * (ex. annuler un paiement déjà débité : il faut le rembourser).
 */
public class IllegalPaymentStateException extends DomainException {

    private final UUID paymentId;
    private final PaymentStatus currentStatus;
    private final PaymentStatus requestedStatus;

    public IllegalPaymentStateException(UUID paymentId, PaymentStatus currentStatus, PaymentStatus requestedStatus) {
        super("Le paiement " + paymentId + " ne peut pas passer de " + currentStatus + " à " + requestedStatus);
        this.paymentId = paymentId;
        this.currentStatus = currentStatus;
        this.requestedStatus = requestedStatus;
    }

    public UUID getPaymentId() { return paymentId; }
    public PaymentStatus getCurrentStatus() { return currentStatus; }
    public PaymentStatus getRequestedStatus() { return requestedStatus; }
}
