package com.carrental.platform.booking.application.port.in;

import com.carrental.platform.booking.domain.model.Booking;

import java.util.UUID;

/**
 * Cas d'utilisation : annuler une réservation.
 */
public interface CancelBookingUseCase {

    /**
     * @throws com.carrental.platform.booking.domain.exception.BookingNotFoundException
     *         réservation introuvable
     * @throws com.carrental.platform.booking.domain.exception.InvalidBookingDatesException
     *         la réservation ne peut pas être annulée (déjà commencée, etc.)
     */
    Booking cancelBooking(UUID bookingId);
}