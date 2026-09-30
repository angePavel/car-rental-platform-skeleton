package com.carrental.platform.vehicle.application.service.fake;

import com.carrental.platform.FakePages;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.vehicle.application.port.out.VehicleRepositoryPort;
import com.carrental.platform.vehicle.domain.model.Vehicle;

import java.util.*;

public class FakeVehicleRepository implements VehicleRepositoryPort {

    private final Map<UUID, Vehicle> storage = new HashMap<>();

    @Override
    public Vehicle save(Vehicle vehicle) {
        UUID id = vehicle.id() != null ? vehicle.id() : UUID.randomUUID();
        Vehicle saved = new Vehicle(
                id, vehicle.ownerId(), vehicle.brand(), vehicle.model(),
                vehicle.year(), vehicle.licensePlate(), vehicle.dailyPrice(),
                vehicle.city(), vehicle.latitude(), vehicle.longitude(),
                vehicle.status()
        );
        storage.put(id, saved);
        return saved;
    }

    @Override
    public Optional<Vehicle> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<Vehicle> findByLicensePlate(String licensePlate) {
        return storage.values().stream()
                .filter(v -> v.licensePlate().equals(licensePlate))
                .findFirst();
    }

    @Override
    public boolean existsByLicensePlate(String licensePlate) {
        return findByLicensePlate(licensePlate).isPresent();
    }

    @Override
    public PageResult<Vehicle> findAll(PageQuery query) {
        return FakePages.slice(findAll(), query);
    }

    /** Toutes les données, pour les assertions des tests (hors port). */
    public List<Vehicle> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Vehicle> findByOwnerId(UUID ownerId) {
        return storage.values().stream()
                .filter(v -> v.ownerId().equals(ownerId))
                .toList();
    }

    @Override
    public List<Vehicle> findByCityIgnoreCase(String city) {
        return storage.values().stream()
                .filter(v -> v.city().equalsIgnoreCase(city))
                .toList();
    }

    @Override
    public boolean deleteById(UUID id) {
        return storage.remove(id) != null;
    }

    // Utilitaires de test
    public void clear() {
        storage.clear();
    }

    public void forceInsert(Vehicle vehicle) {
        storage.put(vehicle.id(), vehicle);
    }
}