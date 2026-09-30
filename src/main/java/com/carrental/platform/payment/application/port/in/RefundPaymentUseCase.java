package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.payment.domain.model.Payment;

import java.util.UUID;

public interface RefundPaymentUseCase {

    /**
     * Rembourse un paiement réussi.
     */
    Payment refundPayment(UUID paymentId);
}