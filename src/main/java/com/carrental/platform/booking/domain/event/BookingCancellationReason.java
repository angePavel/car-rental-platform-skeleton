package com.carrental.platform.booking.domain.event;

/**
 * Pourquoi une réservation a été annulée (partie du contrat public booking::events :
 * les notifications en dépendent).
 */
public enum BookingCancellationReason {
    /** Annulée à la demande d'un utilisateur. */
    CANCELLED_BY_USER,
    /** Le locataire n'a pas payé avant l'échéance. */
    PAYMENT_NOT_COMPLETED,
    /** Le propriétaire n'a pas confirmé avant l'échéance. */
    OWNER_DID_NOT_CONFIRM,
    /** Le paiement n'a pas pu être débité (empreinte expirée ou refusée). */
    PAYMENT_FAILED
}
