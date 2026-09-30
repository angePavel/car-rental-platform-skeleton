package com.carrental.platform.booking.application.port.in;

import com.carrental.platform.booking.domain.model.Booking;

import java.util.UUID;

/**
 * Cas d'utilisation : confirmer une réservation (par le propriétaire).
 */
public interface ConfirmBookingUseCase {

    /**
     * @throws com.carrental.platform.booking.domain.exception.BookingNotFoundException
     *         réservation introuvable
     * @throws com.carrental.platform.booking.domain.exception.InvalidBookingDatesException
     *         la réservation n'est pas dans un état permettant la confirmation
     */
    Booking confirmBooking(UUID bookingId);
}