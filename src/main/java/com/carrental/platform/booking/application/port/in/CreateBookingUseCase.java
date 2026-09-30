package com.carrental.platform.booking.application.port.in;

import com.carrental.platform.booking.domain.model.Booking;

/**
 * Cas d'utilisation : créer une réservation.
 */
public interface CreateBookingUseCase {

    /**
     * @throws com.carrental.platform.booking.domain.exception.InvalidBookingDatesException
     *         dates invalides (fin < début, dans le passé...)
     * @throws com.carrental.platform.booking.domain.exception.RenterCannotRentException
     *         le locataire ne peut pas réserver (KYC, rôle)
     * @throws com.carrental.platform.booking.domain.exception.VehicleNotAvailableException
     *         le véhicule n'est pas disponible ou est déjà réservé
     * @throws com.carrental.platform.booking.domain.exception.DuplicateBookingRequestException
     *         requête identique en cours de traitement au même moment (idempotence)
     * @throws com.carrental.platform.booking.domain.exception.IdempotencyKeyReusedException
     *         clientRequestId déjà utilisé pour une réservation différente
     */
    Booking createBooking(CreateBookingCommand command);
}