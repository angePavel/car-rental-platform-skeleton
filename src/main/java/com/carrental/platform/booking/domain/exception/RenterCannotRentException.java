package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class RenterCannotRentException extends DomainException {

    private final UUID renterId;

    public RenterCannotRentException(UUID renterId) {
        super("L'utilisateur " + renterId + " ne peut pas effectuer de réservation "
                + "(KYC non vérifié ou rôle insuffisant)");
        this.renterId = renterId;
    }

    public UUID getRenterId() {
        return renterId;
    }
}