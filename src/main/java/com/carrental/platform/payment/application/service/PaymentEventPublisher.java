package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.domain.event.PaymentAuthorizedEvent;
import com.carrental.platform.payment.domain.event.PaymentCancelledEvent;
import com.carrental.platform.payment.domain.event.PaymentCapturedEvent;
import com.carrental.platform.payment.domain.event.PaymentRefundedEvent;
import com.carrental.platform.payment.domain.event.PaymentRequestedEvent;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.model.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Traduit le nouveau statut d'un paiement en événement public (payment::events).
 *
 * ⚠️ Un seul endroit décide "quel statut → quel événement" : les services n'ont qu'à
 * appeler {@link #publishFor(Payment)} après chaque changement de statut.
 */
@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final ApplicationEventPublisher publisher;

    public PaymentEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publishFor(Payment payment) {
        Money amount = payment.amount();
        switch (payment.status()) {
            case AWAITING_AUTHORIZATION -> publisher.publishEvent(new PaymentRequestedEvent(
                    payment.id(), payment.reference(), payment.payerId(), amount.amount(), currency(amount),
                    payment.checkoutUrl(), payment.expiresAt()));
            case AUTHORIZED -> publisher.publishEvent(new PaymentAuthorizedEvent(
                    payment.id(), payment.reference(), payment.payerId(), amount.amount(), currency(amount)));
            case CAPTURED -> publisher.publishEvent(new PaymentCapturedEvent(
                    payment.id(), payment.reference(), payment.payerId(), amount.amount(), currency(amount)));
            case CANCELLED -> publisher.publishEvent(new PaymentCancelledEvent(
                    payment.id(), payment.reference(), payment.payerId(), amount.amount(), currency(amount),
                    payment.cancellationReason()));
            case REFUNDED -> {
                Money refunded = payment.refundedAmount() != null ? payment.refundedAmount() : amount;
                publisher.publishEvent(new PaymentRefundedEvent(
                        payment.id(), payment.reference(), payment.payerId(), refunded.amount(), currency(refunded)));
            }
            case REFUND_FAILED -> log.error(
                    "Remboursement ÉCHOUÉ pour le paiement {} (référence {}) : traitement manuel nécessaire",
                    payment.id(), payment.reference());
            case CAPTURE_FAILED -> log.warn("Débit refusé pour le paiement {} (référence {})",
                    payment.id(), payment.reference());
            case REFUND_PENDING -> log.info("Remboursement en cours pour le paiement {}", payment.id());
        }
    }

    private static String currency(Money money) {
        return money.currency().getCurrencyCode();
    }
}
