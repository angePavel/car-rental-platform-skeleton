package com.carrental.platform.vehicle.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;
import lombok.Getter;

import java.util.UUID;


public class VehicleNotFoundException extends DomainException {

    private final UUID vehicleId;

    public VehicleNotFoundException(UUID vehicleId) {
        super("Aucun véhicule trouvé avec l'ID : " + vehicleId);
        this.vehicleId = vehicleId;
    }

    public UUID getVehicleId() {
        return vehicleId;
    }
}