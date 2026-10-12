package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

/**
 * Le paiement n'a pas pu être débité à la confirmation (empreinte expirée ou refusée) :
 * la réservation a été annulée.
 */
public class BookingPaymentFailedException extends DomainException {

    private final UUID bookingId;

    public BookingPaymentFailedException(UUID bookingId) {
        super("Le paiement de la réservation " + bookingId
                + " n'a pas pu être débité (empreinte expirée ou refusée) : la réservation a été annulée");
        this.bookingId = bookingId;
    }

    public UUID getBookingId() { return bookingId; }
}
