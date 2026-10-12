package com.carrental.platform.booking.application.port.in;

import com.carrental.platform.booking.domain.model.Booking;

import java.net.URI;
import java.time.Instant;

/**
 * Résultat de la création d'une réservation : la réservation, et la page où le locataire
 * doit payer avant {@code paymentDeadline}.
 *
 * @param paymentUrl null si la réservation n'attend plus de paiement (requête rejouée après paiement)
 */
public record CreatedBooking(Booking booking, URI paymentUrl, Instant paymentDeadline) {
}
