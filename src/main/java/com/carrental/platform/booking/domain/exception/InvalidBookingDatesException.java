package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

public class InvalidBookingDatesException extends DomainException {

    public InvalidBookingDatesException(String message) {
        super(message);
    }
}