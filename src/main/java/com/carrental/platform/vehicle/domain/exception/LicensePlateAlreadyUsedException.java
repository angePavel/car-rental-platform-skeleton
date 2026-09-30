package com.carrental.platform.vehicle.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;
import lombok.Getter;


public class LicensePlateAlreadyUsedException extends DomainException {

    private final String licensePlate;

    public LicensePlateAlreadyUsedException(String licensePlate) {
        super("La plaque d'immatriculation '" + licensePlate + "' est déjà enregistrée");
        this.licensePlate = licensePlate;
    }

    public String getLicensePlate() {
        return licensePlate;
    }
}