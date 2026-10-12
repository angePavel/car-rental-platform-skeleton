package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.CancelPaymentUseCase;
import com.carrental.platform.payment.application.port.in.CaptureOutcome;
import com.carrental.platform.payment.application.port.in.CapturePaymentUseCase;
import com.carrental.platform.payment.application.port.in.RefundPaymentUseCase;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.CheckoutSnapshot;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.CheckoutStatus;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.RefundSnapshot;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.exception.IllegalPaymentStateException;
import com.carrental.platform.payment.domain.exception.PaymentNotFoundException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import com.carrental.platform.shared.domain.model.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Débit, annulation et remboursement d'un paiement, à la demande d'un autre module.
 *
 * Après chaque appel au prestataire, c'est l'état RENVOYÉ par le prestataire qui est
 * appliqué (via PaymentSynchronizer), pas l'état qu'on espérait : si le débit a échoué
 * parce que l'empreinte avait expiré, le paiement passe à CANCELLED, pas à CAPTURED.
 */
@Service
public class PaymentLifecycleService implements CapturePaymentUseCase, CancelPaymentUseCase, RefundPaymentUseCase {

    private static final Logger log = LoggerFactory.getLogger(PaymentLifecycleService.class);

    private final PaymentRepositoryPort repository;
    private final PaymentProviderPort provider;
    private final PaymentSynchronizer synchronizer;

    public PaymentLifecycleService(PaymentRepositoryPort repository,
                                   PaymentProviderPort provider,
                                   PaymentSynchronizer synchronizer) {
        this.repository = repository;
        this.provider = provider;
        this.synchronizer = synchronizer;
    }

    // ================================================================
    // CapturePaymentUseCase
    // ================================================================

    @Override
    @Transactional
    public CaptureOutcome capture(UUID reference) {
        Optional<Payment> found = repository.findByReference(reference);
        if (found.isEmpty()) {
            log.warn("Débit demandé pour une référence sans paiement : {}", reference);
            return CaptureOutcome.FAILED;
        }
        Payment payment = found.get();
        if (payment.status() == PaymentStatus.CAPTURED) {
            return CaptureOutcome.CAPTURED;   // déjà débité : idempotent
        }
        if (payment.status() != PaymentStatus.AUTHORIZED) {
            log.warn("Débit impossible pour le paiement {} : statut {}", payment.id(), payment.status());
            return CaptureOutcome.FAILED;
        }

        Payment updated = synchronizer.applyProviderState(payment,
                provider.capture(payment.providerPaymentId(), "capture:" + reference));

        if (updated.status() == PaymentStatus.CAPTURED) {
            return CaptureOutcome.CAPTURED;
        }
        if (updated.status() == PaymentStatus.AUTHORIZED) {
            // Refusé sans que l'empreinte ait changé d'état chez le prestataire
            synchronizer.transition(updated, Payment::captureFailed);
        }
        return CaptureOutcome.FAILED;
    }

    // ================================================================
    // CancelPaymentUseCase
    // ================================================================

    @Override
    @Transactional
    public void cancel(UUID reference) {
        Optional<Payment> found = repository.findByReference(reference);
        if (found.isEmpty()) {
            return;   // rien à annuler
        }
        Payment payment = found.get();
        switch (payment.status()) {
            case AWAITING_AUTHORIZATION -> cancelCheckout(payment);
            case AUTHORIZED -> releaseAuthorization(payment);
            case CANCELLED, CAPTURE_FAILED -> { }   // déjà terminé, rien n'a été débité
            default -> throw new IllegalPaymentStateException(
                    payment.id(), payment.status(), PaymentStatus.CANCELLED);
        }
    }

    private void cancelCheckout(Payment payment) {
        CheckoutSnapshot checkout = provider.expireCheckout(payment.providerSessionId());
        if (checkout.status() == CheckoutStatus.COMPLETE && checkout.providerPaymentId() != null) {
            // Le client a payé entre-temps : on libère l'empreinte qui vient d'être posée
            Payment authorized = synchronizer.applyProviderState(payment,
                    provider.fetchPayment(checkout.providerPaymentId()));
            if (authorized.status() == PaymentStatus.AUTHORIZED) {
                releaseAuthorization(authorized);
            }
            return;
        }
        synchronizer.transition(payment, p -> p.cancel(PaymentCancellationReason.CHECKOUT_CANCELLED));
    }

    private void releaseAuthorization(Payment payment) {
        synchronizer.applyProviderState(payment,
                provider.cancelAuthorization(payment.providerPaymentId(), "cancel:" + payment.reference()));
    }

    // ================================================================
    // RefundPaymentUseCase
    // ================================================================

    @Override
    @Transactional
    public void refund(UUID reference, Money amount) {
        Payment payment = repository.findByReference(reference)
                .orElseThrow(() -> PaymentNotFoundException.byReference(reference));

        if (payment.status() == PaymentStatus.REFUND_PENDING || payment.status() == PaymentStatus.REFUNDED) {
            return;   // déjà demandé : on ne rembourse jamais deux fois
        }
        if (payment.status() != PaymentStatus.CAPTURED) {
            throw new IllegalPaymentStateException(payment.id(), payment.status(), PaymentStatus.REFUND_PENDING);
        }
        if (amount.isGreaterThan(payment.amount())) {
            throw new IllegalArgumentException(
                    "Remboursement de " + amount + " supérieur au paiement de " + payment.amount());
        }

        RefundSnapshot refund = provider.refund(payment.providerPaymentId(), amount, "refund:" + reference);
        Payment pending = synchronizer.transition(payment, p -> p.refundRequested(refund.refundId(), amount));
        synchronizer.applyRefundState(pending, refund);
    }
}
