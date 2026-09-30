package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

/**
 * Le clientRequestId a déjà servi pour une réservation DIFFÉRENTE
 * (autre véhicule, autre locataire ou autres dates).
 *
 * ⚠️ Renvoyer silencieusement l'ancienne réservation ferait croire au client
 * que sa nouvelle demande a été enregistrée. On refuse explicitement → 422.
 */
public class IdempotencyKeyReusedException extends DomainException {

    private final UUID clientRequestId;
    private final UUID existingBookingId;

    public IdempotencyKeyReusedException(UUID clientRequestId, UUID existingBookingId) {
        super("Ce clientRequestId a déjà été utilisé pour une autre réservation (" + existingBookingId
                + "). Générez un nouveau clientRequestId pour une nouvelle demande.");
        this.clientRequestId = clientRequestId;
        this.existingBookingId = existingBookingId;
    }

    public UUID getClientRequestId() { return clientRequestId; }
    public UUID getExistingBookingId() { return existingBookingId; }
}
