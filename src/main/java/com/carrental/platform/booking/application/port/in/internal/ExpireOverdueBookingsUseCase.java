package com.carrental.platform.booking.application.port.in.internal;

import java.util.List;
import java.util.UUID;

/**
 * Annulation des réservations que le propriétaire n'a pas confirmées à temps.
 * Deux méthodes pour que chaque réservation soit traitée dans SA transaction :
 * un échec sur l'une n'empêche pas les autres.
 */
public interface ExpireOverdueBookingsUseCase {

    List<UUID> findOverdueBookingIds();

    /** Sans effet si la réservation n'est plus en retard (confirmée entre-temps…). */
    void expireIfOverdue(UUID bookingId);
}
