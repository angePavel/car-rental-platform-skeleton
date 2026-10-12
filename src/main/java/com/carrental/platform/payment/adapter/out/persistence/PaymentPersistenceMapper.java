package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.model.Money;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Currency;

/**
 * Mapper Domaine ↔ Entity JPA.
 */
@Component
public class PaymentPersistenceMapper {

    public PaymentEntity toEntity(Payment payment) {
        PaymentEntity entity = new PaymentEntity();
        entity.setId(payment.id());
        updateEntity(entity, payment);
        return entity;
    }

    /**
     * Recopie l'état du domaine sur une entité existante (mise à jour).
     * id et version ne sont jamais touchés : l'id est immuable, la version est gérée par Hibernate.
     */
    public void updateEntity(PaymentEntity entity, Payment payment) {
        entity.setReferenceId(payment.reference());
        entity.setPayerId(payment.payerId());
        entity.setAmount(payment.amount().amount());
        entity.setCurrency(payment.amount().currency().getCurrencyCode());
        entity.setStatus(payment.status());
        entity.setCancellationReason(payment.cancellationReason());
        entity.setRefundedAmount(payment.refundedAmount() != null ? payment.refundedAmount().amount() : null);
        entity.setProviderSessionId(payment.providerSessionId());
        entity.setProviderPaymentId(payment.providerPaymentId());
        entity.setProviderRefundId(payment.providerRefundId());
        entity.setCheckoutUrl(payment.checkoutUrl() != null ? payment.checkoutUrl().toString() : null);
        entity.setExpiresAt(payment.expiresAt());
        entity.setCreatedAt(payment.createdAt());
    }

    public Payment toDomain(PaymentEntity entity) {
        Currency currency = Currency.getInstance(entity.getCurrency());
        return new Payment(
                entity.getId(),
                entity.getReferenceId(),
                entity.getPayerId(),
                new Money(entity.getAmount(), currency),
                entity.getStatus(),
                entity.getCancellationReason(),
                money(entity.getRefundedAmount(), currency),
                entity.getProviderSessionId(),
                entity.getProviderPaymentId(),
                entity.getProviderRefundId(),
                entity.getCheckoutUrl() != null ? URI.create(entity.getCheckoutUrl()) : null,
                entity.getExpiresAt(),
                entity.getCreatedAt()
        );
    }

    private static Money money(BigDecimal amount, Currency currency) {
        return amount != null ? new Money(amount, currency) : null;
    }
}
