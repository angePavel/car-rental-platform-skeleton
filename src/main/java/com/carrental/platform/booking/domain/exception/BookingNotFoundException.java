package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class BookingNotFoundException extends DomainException {

    private final UUID bookingId;

    public BookingNotFoundException(UUID bookingId) {
        super("Aucune réservation trouvée avec l'ID : " + bookingId);
        this.bookingId = bookingId;
    }

    public UUID getBookingId() {
        return bookingId;
    }
}