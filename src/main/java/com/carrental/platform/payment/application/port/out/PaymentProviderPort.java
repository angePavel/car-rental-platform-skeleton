package com.carrental.platform.payment.application.port.out;

import com.carrental.platform.shared.domain.model.Money;

import java.net.URI;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

/**
 * Port de sortie vers le prestataire de paiement (Stripe aujourd'hui).
 *
 * ⚠️ Inversion de dépendance : c'est le module payment qui définit CE DONT IL A BESOIN,
 * en termes neutres. L'adapter Stripe implémente ce contrat ; changer de prestataire
 * = écrire un autre adapter, sans toucher aux services ni au domaine.
 *
 * Les opérations d'écriture prennent une clé d'idempotence : rejouer un appel avec la même clé
 * (timeout, retry) ne débite / ne rembourse jamais deux fois.
 * Les opérations "fetch" relisent l'état réel chez le prestataire (source de vérité).
 */
public interface PaymentProviderPort {

    /** Montant minimum accepté par le prestataire dans cette devise. */
    Money minimumAmount(Currency currency);

    ProviderCheckout createCheckout(CheckoutRequest request);

    CheckoutSnapshot fetchCheckout(String sessionId);

    /** Ferme une page de paiement encore ouverte. Renvoie l'état réel après la tentative. */
    CheckoutSnapshot expireCheckout(String sessionId);

    ProviderPaymentSnapshot fetchPayment(String providerPaymentId);

    /** Débite une empreinte. En cas de refus, renvoie l'état réel du paiement au lieu d'échouer. */
    ProviderPaymentSnapshot capture(String providerPaymentId, String idempotencyKey);

    /** Libère une empreinte. Renvoie l'état réel après la tentative. */
    ProviderPaymentSnapshot cancelAuthorization(String providerPaymentId, String idempotencyKey);

    RefundSnapshot refund(String providerPaymentId, Money amount, String idempotencyKey);

    RefundSnapshot fetchRefund(String refundId);

    // ================================================================
    // Types échangés (neutres, sans aucun type du SDK Stripe)
    // ================================================================

    record CheckoutRequest(UUID reference, Money amount, String description, Instant expiresAt,
                           String idempotencyKey) {
    }

    record ProviderCheckout(String sessionId, URI url, Instant expiresAt) {
    }

    enum CheckoutStatus { OPEN, COMPLETE, EXPIRED }

    /** {@code providerPaymentId} n'existe qu'une fois la page validée par le client. */
    record CheckoutSnapshot(String sessionId, CheckoutStatus status, String providerPaymentId) {
    }

    enum ProviderPaymentStatus {
        /** Le client n'a pas encore fini de payer. */
        AWAITING_PAYMENT,
        /** Empreinte posée, prête à être débitée. */
        AUTHORIZED,
        CAPTURED,
        /** Annulé par nous (avant ou après empreinte). */
        CANCELLED,
        /** Empreinte expirée chez la banque. */
        AUTHORIZATION_EXPIRED
    }

    /** {@code reference} est relue dans les métadonnées posées à la création. */
    record ProviderPaymentSnapshot(String providerPaymentId, ProviderPaymentStatus status, UUID reference) {
    }

    enum RefundStatus { PENDING, SUCCEEDED, FAILED }

    record RefundSnapshot(String refundId, RefundStatus status, String providerPaymentId, Money amount) {
    }
}
