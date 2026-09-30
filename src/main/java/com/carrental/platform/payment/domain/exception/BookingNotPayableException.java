package com.carrental.platform.payment.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class BookingNotPayableException extends DomainException {
    private final UUID bookingId;

    public BookingNotPayableException(UUID bookingId) {
        super("La réservation " + bookingId + " n'est pas dans un état payable");
        this.bookingId = bookingId;
    }

    public UUID getBookingId() { return bookingId; }
}