package com.carrental.platform.payment.domain.model;

import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.exception.IllegalPaymentStateException;
import com.carrental.platform.shared.domain.model.Money;

import java.net.URI;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Modèle métier : un paiement avec empreinte bancaire (autorisation puis débit).
 *
 * ⚠️ Générique : il ne connaît pas les réservations. {@code reference} est l'identifiant
 * de ce qui est payé (ici, l'id d'une réservation), sans que payment sache ce que c'est.
 *
 * ⚠️ Machine à états : chaque méthode de transition vérifie qu'elle est autorisée
 * (voir {@link PaymentStatus#nextStatuses()}). Une transition DÉJÀ faite est un no-op :
 * les webhooks du prestataire peuvent arriver en double ou dans le désordre.
 *
 * Aucune annotation technique, aucun type Stripe : les identifiants du prestataire
 * sont de simples chaînes.
 */
public record Payment(
        UUID id,
        UUID reference,
        UUID payerId,
        Money amount,
        PaymentStatus status,
        PaymentCancellationReason cancellationReason,
        Money refundedAmount,
        String providerSessionId,
        String providerPaymentId,
        String providerRefundId,
        URI checkoutUrl,
        Instant expiresAt,
        Instant createdAt
) {

    public Payment {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(payerId, "payerId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(status, "status");
    }

    /**
     * Nouveau paiement : la page de paiement du prestataire vient d'être créée.
     */
    public static Payment awaitingAuthorization(UUID reference, UUID payerId, Money amount,
                                                String providerSessionId, URI checkoutUrl,
                                                Instant expiresAt, Instant now) {
        return new Payment(null, reference, payerId, amount, PaymentStatus.AWAITING_AUTHORIZATION,
                null, null, providerSessionId, null, null, checkoutUrl, expiresAt, now);
    }

    // ================================================================
    // Transitions
    // ================================================================

    public Payment authorize(String providerPaymentId) {
        Objects.requireNonNull(providerPaymentId, "providerPaymentId");
        return transitionTo(PaymentStatus.AUTHORIZED, providerPaymentId, cancellationReason,
                refundedAmount, providerRefundId);
    }

    public Payment capture() {
        return transitionTo(PaymentStatus.CAPTURED, providerPaymentId, cancellationReason,
                refundedAmount, providerRefundId);
    }

    public Payment captureFailed() {
        return transitionTo(PaymentStatus.CAPTURE_FAILED, providerPaymentId, cancellationReason,
                refundedAmount, providerRefundId);
    }

    public Payment cancel(PaymentCancellationReason reason) {
        Objects.requireNonNull(reason, "reason");
        return transitionTo(PaymentStatus.CANCELLED, providerPaymentId, reason,
                refundedAmount, providerRefundId);
    }

    public Payment refundRequested(String refundId, Money refundAmount) {
        Objects.requireNonNull(refundId, "refundId");
        if (refundAmount.isGreaterThan(amount)) {
            throw new IllegalArgumentException(
                    "Impossible de rembourser " + refundAmount + " sur un paiement de " + amount);
        }
        return transitionTo(PaymentStatus.REFUND_PENDING, providerPaymentId, cancellationReason,
                refundAmount, refundId);
    }

    public Payment refunded() {
        return transitionTo(PaymentStatus.REFUNDED, providerPaymentId, cancellationReason,
                refundedAmount, providerRefundId);
    }

    public Payment refundFailed() {
        return transitionTo(PaymentStatus.REFUND_FAILED, providerPaymentId, cancellationReason,
                refundedAmount, providerRefundId);
    }

    /**
     * Le paiement peut-il encore passer au statut demandé ? (ou y est-il déjà)
     * Utile pour appliquer sans erreur un état lu chez le prestataire.
     */
    public boolean canMoveTo(PaymentStatus target) {
        return status == target || status.canTransitionTo(target);
    }

    private Payment transitionTo(PaymentStatus target, String newProviderPaymentId,
                                 PaymentCancellationReason newReason,
                                 Money newRefundedAmount, String newRefundId) {
        if (status == target) {
            return this;   // déjà fait : rejeu d'un webhook, double clic…
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalPaymentStateException(id, status, target);
        }
        return new Payment(id, reference, payerId, amount, target, newReason, newRefundedAmount,
                providerSessionId, newProviderPaymentId, newRefundId, checkoutUrl, expiresAt, createdAt);
    }
}
