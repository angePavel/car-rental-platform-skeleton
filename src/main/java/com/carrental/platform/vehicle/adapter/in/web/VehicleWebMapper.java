package com.carrental.platform.vehicle.adapter.in.web;

import com.carrental.platform.vehicle.adapter.in.web.dto.CreateVehicleRequest;
import com.carrental.platform.vehicle.adapter.in.web.dto.VehicleResponse;
import com.carrental.platform.vehicle.application.port.in.CreateVehicleCommand;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import org.springframework.stereotype.Component;

/**
 * Mapper de conversion entre les DTOs web et le monde applicatif/domaine.
 */
@Component
public class VehicleWebMapper {

    /**
     * DTO entrant → Commande applicative.
     */
    public CreateVehicleCommand toCommand(CreateVehicleRequest request) {
        return new CreateVehicleCommand(
                request.ownerId(),
                request.brand(),
                request.model(),
                request.year(),
                request.licensePlate(),
                request.dailyPrice(),
                request.city(),
                request.latitude(),
                request.longitude()
        );
    }

    /**
     * Domaine → DTO sortant.
     */
    public VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.id(),
                vehicle.ownerId(),
                vehicle.brand(),
                vehicle.model(),
                vehicle.year(),
                vehicle.licensePlate(),
                vehicle.dailyPrice(),
                vehicle.city(),
                vehicle.latitude(),
                vehicle.longitude(),
                vehicle.status()
        );
    }
}