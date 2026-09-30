package com.carrental.platform.booking.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.time.LocalDateTime;
import java.util.UUID;

public class VehicleNotAvailableException extends DomainException {

    private final UUID vehicleId;
    private final LocalDateTime startDate;
    private final LocalDateTime endDate;

    public VehicleNotAvailableException(UUID vehicleId, LocalDateTime startDate, LocalDateTime endDate) {
        super("Le véhicule " + vehicleId + " n'est pas disponible du "
                + startDate + " au " + endDate);
        this.vehicleId = vehicleId;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public UUID getVehicleId() { return vehicleId; }
    public LocalDateTime getStartDate() { return startDate; }
    public LocalDateTime getEndDate() { return endDate; }
}