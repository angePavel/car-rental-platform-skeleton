package com.carrental.platform.booking.application.service.fake;

import com.carrental.platform.booking.application.port.out.VehicleLookupPort;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class FakeVehicleLookup implements VehicleLookupPort {

    private record VehicleInfo(BigDecimal dailyPrice, UUID ownerId, boolean available) {}

    private final Map<UUID, VehicleInfo> vehicles = new HashMap<>();

    @Override
    public boolean canBeRented(UUID vehicleId) {
        VehicleInfo info = vehicles.get(vehicleId);
        return info != null && info.available();
    }

    @Override
    public Optional<BigDecimal> getDailyPrice(UUID vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId)).map(VehicleInfo::dailyPrice);
    }

    @Override
    public Optional<UUID> getOwnerId(UUID vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId)).map(VehicleInfo::ownerId);
    }

    public void registerAvailableVehicle(UUID vehicleId, BigDecimal dailyPrice, UUID ownerId) {
        vehicles.put(vehicleId, new VehicleInfo(dailyPrice, ownerId, true));
    }

    public void registerUnavailableVehicle(UUID vehicleId, BigDecimal dailyPrice, UUID ownerId) {
        vehicles.put(vehicleId, new VehicleInfo(dailyPrice, ownerId, false));
    }

    public void clear() { vehicles.clear(); }
}