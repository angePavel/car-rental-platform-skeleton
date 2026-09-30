package com.carrental.platform.vehicle.domain.exception;


import com.carrental.platform.shared.domain.exception.DomainException;

public class VehicleValidationException extends DomainException {

    public VehicleValidationException(String message) {
        super(message);
    }
}