package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.booking.domain.model.BookingStatus;
import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

/**
 * L'action demandée est impossible dans l'état actuel de la réservation
 * (ex. confirmer une réservation annulée, annuler une réservation déjà commencée).
 * ⚠️ À distinguer d'InvalidBookingDatesException : ici la requête est valide,
 * c'est l'ÉTAT de la ressource qui l'interdit → 409 Conflict (et non 400).
 */
public class InvalidBookingStateException extends DomainException {

    private final UUID bookingId;
    private final BookingStatus currentStatus;

    public InvalidBookingStateException(UUID bookingId, BookingStatus currentStatus, String message) {
        super(message);
        this.bookingId = bookingId;
        this.currentStatus = currentStatus;
    }

    public UUID getBookingId() { return bookingId; }
    public BookingStatus getCurrentStatus() { return currentStatus; }
}
