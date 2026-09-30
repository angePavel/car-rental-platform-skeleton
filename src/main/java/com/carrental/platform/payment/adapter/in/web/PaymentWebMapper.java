package com.carrental.platform.payment.adapter.in.web;

import com.carrental.platform.payment.adapter.in.web.dto.PaymentResponse;
import com.carrental.platform.payment.domain.model.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentWebMapper {

    public PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.id(),
                payment.bookingId(),
                payment.amount(),
                payment.currency(),
                payment.status(),
                payment.transactionId()
        );
    }
}