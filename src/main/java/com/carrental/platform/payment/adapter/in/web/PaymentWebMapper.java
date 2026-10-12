package com.carrental.platform.payment.adapter.in.web;

import com.carrental.platform.payment.adapter.in.web.dto.PaymentResponse;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.springframework.stereotype.Component;

@Component
public class PaymentWebMapper {

    public PaymentResponse toResponse(Payment payment) {
        boolean awaitingCustomer = payment.status() == PaymentStatus.AWAITING_AUTHORIZATION;
        return new PaymentResponse(
                payment.id(),
                payment.reference(),
                payment.payerId(),
                payment.amount().amount(),
                payment.amount().currency().getCurrencyCode(),
                payment.status(),
                payment.cancellationReason(),
                payment.refundedAmount() != null ? payment.refundedAmount().amount() : null,
                awaitingCustomer ? payment.checkoutUrl() : null,
                payment.expiresAt(),
                payment.createdAt()
        );
    }
}
