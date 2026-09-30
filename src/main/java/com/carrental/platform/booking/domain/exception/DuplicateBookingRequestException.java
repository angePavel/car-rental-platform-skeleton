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

    public UUID getClientRequestId() { return clientRequestId; }
    public UUID getExistingBookingId() { return existingBookingId; }
}