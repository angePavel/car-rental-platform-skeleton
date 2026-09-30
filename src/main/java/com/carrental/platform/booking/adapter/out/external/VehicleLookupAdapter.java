package com.carrental.platform.booking.adapter.out.external;

import com.carrental.platform.booking.application.port.out.VehicleLookupPort;
import com.carrental.platform.vehicle.application.port.in.VehicleQueryUseCase;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter inter-modules : implémente VehicleLookupPort (défini dans booking)
 * en appelant VehicleQueryUseCase (API publique du module vehicle).
 */
@Component
public class VehicleLookupAdapter implements VehicleLookupPort {

    private final VehicleQueryUseCase vehicleQueryUseCase;

    public VehicleLookupAdapter(VehicleQueryUseCase vehicleQueryUseCase) {
        this.vehicleQueryUseCase = vehicleQueryUseCase;
    }

    @Override
    public boolean canBeRented(UUID vehicleId) {
        return vehicleQueryUseCase.isAvailable(vehicleId);
    }

    @Override
    public Optional<BigDecimal> getDailyPrice(UUID vehicleId) {
        return vehicleQueryUseCase.findById(vehicleId)
                .map(Vehicle::dailyPrice);
    }

    @Override
    public Optional<UUID> getOwnerId(UUID vehicleId) {
        return vehicleQueryUseCase.findById(vehicleId)
                .map(Vehicle::ownerId);
    }
}