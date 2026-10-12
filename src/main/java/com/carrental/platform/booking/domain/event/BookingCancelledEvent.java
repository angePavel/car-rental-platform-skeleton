package com.carrental.platform.booking.domain.event;

import java.util.UUID;

/**
 * @param ownerId             propriétaire du véhicule (null si inconnu)
 * @param wasSubmittedToOwner la demande lui avait-elle été soumise ? Si oui, il doit être prévenu.
 */
public record BookingCancelledEvent(
        UUID bookingId,
        UUID vehicleId,
        UUID renterId,
        UUID ownerId,
        BookingCancellationReason reason,
        boolean wasSubmittedToOwner
) {}
