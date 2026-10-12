package com.carrental.platform.booking.application.port.in.internal;

import java.util.UUID;

/**
 * Réactions de la réservation à l'évolution de son paiement.
 * Toutes idempotentes : un même événement peut être livré plusieurs fois.
 */
public interface HandleBookingPaymentUseCase {

    /** Empreinte posée → la demande part chez le propriétaire. */
    void onPaymentAuthorized(UUID bookingId);

    /** Le locataire n'a pas payé à temps → annulation. */
    void onCheckoutExpired(UUID bookingId);

    /** L'empreinte a expiré avant d'être débitée → annulation. */
    void onAuthorizationExpired(UUID bookingId);

    /** Débit constaté (réconciliation si la confirmation avait échoué après le débit). */
    void onPaymentCaptured(UUID bookingId);
}
