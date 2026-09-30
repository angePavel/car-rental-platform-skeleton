package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.payment.domain.model.Payment;

import java.util.UUID;

public interface ProcessPaymentUseCase {

    /**
     * Traite un paiement pour une réservation.
     * @throws com.carrental.platform.payment.domain.exception.PaymentFailedException
     * @throws com.carrental.platform.payment.domain.exception.BookingNotPayableException
     */
    Payment processPayment(ProcessPaymentCommand command);
}