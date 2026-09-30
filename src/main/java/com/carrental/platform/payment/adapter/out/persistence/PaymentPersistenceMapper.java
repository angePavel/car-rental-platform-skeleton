package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.domain.model.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentPersistenceMapper {

    public PaymentEntity toEntity(Payment payment) {
        if (payment == null) return null;

        return PaymentEntity.builder()
                .id(payment.id())
                .bookingId(payment.bookingId())
                .amount(payment.amount())
                .currency(payment.currency())
                .status(payment.status())
                .transactionId(payment.transactionId())
                .idempotencyKey(payment.idempotencyKey())
                .build();
    }

    public Payment toDomain(PaymentEntity entity) {
        if (entity == null) return null;

        return new Payment(
                entity.getId(),
                entity.getBookingId(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getStatus(),
                entity.getTransactionId(),
                entity.getIdempotencyKey()
        );
    }
}