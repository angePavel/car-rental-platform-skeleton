package com.carrental.platform.vehicle.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;


import java.util.UUID;


public class InvalidOwnerException extends DomainException {

    private final UUID ownerId;

    public InvalidOwnerException(UUID ownerId) {
        super("L'utilisateur " + ownerId + " ne peut pas être propriétaire de véhicule " +
                "(KYC non vérifié ou rôle insuffisant)");
        this.ownerId = ownerId;
    }

    public UUID getOwnerId() {
        return ownerId;
    }
}