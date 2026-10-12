package com.carrental.platform.payment.domain.event;

/**
 * Pourquoi un paiement a été annulé. Fait partie du contrat public (payment::events) :
 * les modules qui écoutent PaymentCancelledEvent réagissent différemment selon la raison.
 */
public enum PaymentCancellationReason {

    /** Le client n'a pas payé avant l'expiration de la page de paiement. */
    CHECKOUT_EXPIRED,
    /** La page de paiement a été fermée à la demande de l'application, avant tout paiement. */
    CHECKOUT_CANCELLED,
    /** L'empreinte a été libérée à la demande de l'application : rien n'a été débité. */
    RELEASED,
    /** L'empreinte a expiré chez la banque (≈ 7 jours) avant d'avoir été débitée. */
    AUTHORIZATION_EXPIRED;

    /** Des fonds avaient-ils été bloqués sur la carte du client ? */
    public boolean wasAuthorized() {
        return this == RELEASED || this == AUTHORIZATION_EXPIRED;
    }
}
