package com.carrental.platform.payment.domain.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Cycle de vie d'un paiement avec empreinte bancaire (autorisation puis débit).
 *
 * <pre>
 * AWAITING_AUTHORIZATION ──▶ AUTHORIZED ──▶ CAPTURED ──▶ REFUND_PENDING ──▶ REFUNDED
 *          │                    │   │                        │
 *          ▼                    ▼   ▼                        ▼
 *      CANCELLED            CANCELLED CAPTURE_FAILED     REFUND_FAILED
 * </pre>
 *
 * Les transitions autorisées sont définies ICI, une seule fois : le reste du code
 * ne peut pas faire passer un paiement remboursé à "autorisé", par exemple.
 */
public enum PaymentStatus {

    /** Page de paiement ouverte, le client n'a pas encore saisi sa carte. */
    AWAITING_AUTHORIZATION,
    /** Empreinte posée : les fonds sont bloqués sur la carte, rien n'est encore débité. */
    AUTHORIZED,
    /** Fonds réellement débités. */
    CAPTURED,
    /** Le débit a échoué (empreinte expirée, refusée…). */
    CAPTURE_FAILED,
    /** Remboursement demandé, pas encore confirmé par le prestataire. */
    REFUND_PENDING,
    REFUNDED,
    /** Le prestataire n'a pas pu rembourser : traitement manuel nécessaire. */
    REFUND_FAILED,
    /** Page expirée/fermée avant paiement, ou empreinte libérée. Voir PaymentCancellationReason. */
    CANCELLED;

    public Set<PaymentStatus> nextStatuses() {
        return switch (this) {
            case AWAITING_AUTHORIZATION -> EnumSet.of(AUTHORIZED, CANCELLED);
            case AUTHORIZED -> EnumSet.of(CAPTURED, CAPTURE_FAILED, CANCELLED);
            case CAPTURED -> EnumSet.of(REFUND_PENDING, REFUNDED, REFUND_FAILED);
            case REFUND_PENDING -> EnumSet.of(REFUNDED, REFUND_FAILED);
            case REFUND_FAILED -> EnumSet.of(REFUND_PENDING, REFUNDED);
            case CAPTURE_FAILED, REFUNDED, CANCELLED -> EnumSet.noneOf(PaymentStatus.class);
        };
    }

    public boolean canTransitionTo(PaymentStatus target) {
        return nextStatuses().contains(target);
    }
}
