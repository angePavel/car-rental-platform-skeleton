package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.provider.ProviderObjectType;
import com.carrental.platform.payment.application.port.in.provider.SynchronizePaymentUseCase;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.CheckoutSnapshot;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.ProviderPaymentSnapshot;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.RefundSnapshot;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Aligne les paiements sur leur état RÉEL chez le prestataire.
 *
 * ⚠️ Principe : on ne fait pas confiance au contenu d'un webhook, ni à son ordre d'arrivée.
 * On relit l'objet chez le prestataire, puis on applique les transitions nécessaires.
 * Appliquer deux fois le même état ne change rien : tout est idempotent.
 */
@Service
public class PaymentSynchronizer implements SynchronizePaymentUseCase {

    private static final Logger log = LoggerFactory.getLogger(PaymentSynchronizer.class);

    private final PaymentRepositoryPort repository;
    private final PaymentProviderPort provider;
    private final PaymentEventPublisher events;

    public PaymentSynchronizer(PaymentRepositoryPort repository,
                               PaymentProviderPort provider,
                               PaymentEventPublisher events) {
        this.repository = repository;
        this.provider = provider;
        this.events = events;
    }

    @Override
    @Transactional
    public void synchronize(ProviderObjectType objectType, String objectId) {
        switch (objectType) {
            case CHECKOUT_SESSION -> synchronizeCheckout(objectId);
            case PAYMENT -> synchronizePayment(objectId);
            case REFUND -> synchronizeRefund(objectId);
        }
    }

    // ================================================================
    // Utilisé aussi par PaymentLifecycleService (public car appelé à travers le proxy Spring)
    // ================================================================

    /**
     * Applique une transition ; si le statut change, enregistre et publie l'événement correspondant.
     */
    public Payment transition(Payment current, UnaryOperator<Payment> change) {
        Payment next = change.apply(current);
        if (next.status() == current.status()) {
            return current;
        }
        Payment saved = repository.save(next);
        events.publishFor(saved);
        return saved;
    }

    public Payment applyProviderState(Payment payment, ProviderPaymentSnapshot snapshot) {
        return switch (snapshot.status()) {
            case AWAITING_PAYMENT -> payment;
            case AUTHORIZED -> moveIfPossible(payment, PaymentStatus.AUTHORIZED,
                    p -> p.authorize(snapshot.providerPaymentId()));
            case CAPTURED -> {
                // L'empreinte a pu nous échapper (webhook perdu) : on rattrape l'étape manquante
                Payment authorized = moveIfPossible(payment, PaymentStatus.AUTHORIZED,
                        p -> p.authorize(snapshot.providerPaymentId()));
                yield moveIfPossible(authorized, PaymentStatus.CAPTURED, Payment::capture);
            }
            case CANCELLED -> moveIfPossible(payment, PaymentStatus.CANCELLED, p -> p.cancel(
                    p.status() == PaymentStatus.AWAITING_AUTHORIZATION
                            ? PaymentCancellationReason.CHECKOUT_CANCELLED
                            : PaymentCancellationReason.RELEASED));
            case AUTHORIZATION_EXPIRED -> moveIfPossible(payment, PaymentStatus.CANCELLED,
                    p -> p.cancel(PaymentCancellationReason.AUTHORIZATION_EXPIRED));
        };
    }

    public Payment applyRefundState(Payment payment, RefundSnapshot refund) {
        // Remboursement fait hors de l'application (dashboard Stripe) : on l'enregistre d'abord
        Payment pending = payment.status() == PaymentStatus.CAPTURED
                ? moveIfPossible(payment, PaymentStatus.REFUND_PENDING,
                        p -> p.refundRequested(refund.refundId(), refund.amount()))
                : payment;
        return switch (refund.status()) {
            case PENDING -> pending;
            case SUCCEEDED -> moveIfPossible(pending, PaymentStatus.REFUNDED, Payment::refunded);
            case FAILED -> moveIfPossible(pending, PaymentStatus.REFUND_FAILED, Payment::refundFailed);
        };
    }

    // ================================================================
    // Détails
    // ================================================================

    private void synchronizeCheckout(String sessionId) {
        Optional<Payment> payment = repository.findByProviderSessionId(sessionId);
        if (payment.isEmpty()) {
            log.warn("Événement pour une page de paiement inconnue : {}", sessionId);
            return;
        }
        CheckoutSnapshot checkout = provider.fetchCheckout(sessionId);
        switch (checkout.status()) {
            case OPEN -> { }
            case EXPIRED -> moveIfPossible(payment.get(), PaymentStatus.CANCELLED,
                    p -> p.cancel(PaymentCancellationReason.CHECKOUT_EXPIRED));
            case COMPLETE -> {
                if (checkout.providerPaymentId() != null) {
                    applyProviderState(payment.get(), provider.fetchPayment(checkout.providerPaymentId()));
                }
            }
        }
    }

    private void synchronizePayment(String providerPaymentId) {
        ProviderPaymentSnapshot snapshot = provider.fetchPayment(providerPaymentId);
        // L'événement "empreinte posée" peut arriver AVANT celui de la page validée :
        // le paiement n'a alors pas encore l'id prestataire, on le retrouve par sa référence.
        Optional<Payment> payment = repository.findByProviderPaymentId(providerPaymentId)
                .or(() -> Optional.ofNullable(snapshot.reference()).flatMap(repository::findByReference));
        payment.ifPresentOrElse(
                p -> applyProviderState(p, snapshot),
                () -> log.warn("Événement pour un paiement inconnu : {}", providerPaymentId));
    }

    private void synchronizeRefund(String refundId) {
        RefundSnapshot refund = provider.fetchRefund(refundId);
        repository.findByProviderPaymentId(refund.providerPaymentId()).ifPresentOrElse(
                p -> applyRefundState(p, refund),
                () -> log.warn("Événement pour un remboursement inconnu : {}", refundId));
    }

    /**
     * Ignore les transitions devenues impossibles : l'état local est déjà plus avancé
     * (ex. événement "empreinte posée" reçu après le débit).
     */
    private Payment moveIfPossible(Payment payment, PaymentStatus target, UnaryOperator<Payment> change) {
        if (!payment.canMoveTo(target)) {
            log.debug("Transition {} → {} ignorée pour le paiement {}", payment.status(), target, payment.id());
            return payment;
        }
        return transition(payment, change);
    }
}
