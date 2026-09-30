package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class DuplicateBookingRequestException extends DomainException {

    private final UUID clientRequestId;
    private final UUID existingBookingId;

    public DuplicateBookingRequestException(UUID clientRequestId, UUID existingBookingId) {
        super("Requête déjà traitée. Réservation existante : " + existingBookingId);
        this.clientRequestId = clientRequestId;
        this.existingBookingId = existingBookingId;
    }

    /**
     * Deux requêtes avec le même clientRequestId traitées EN MÊME TEMPS :
     * la réservation de l'autre requête n'est pas encore visible.
     * Le client peut rejouer sa requête : il recevra la réservation créée.
     */
    public DuplicateBookingRequestException(UUID clientRequestId) {
        super("Une requête avec ce clientRequestId est déjà en cours de traitement. Réessayez.");
        this.clientRequestId = clientRequestId;
        this.existingBookingId = null;
    }

    public UUID getClientRequestId() { return clientRequestId; }
    public UUID getExistingBookingId() { return existingBookingId; }
}