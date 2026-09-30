package com.carrental.platform.vehicle.application.port.out;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.vehicle.domain.model.Vehicle;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de sortie : besoin du module vehicle vis-à-vis de la persistance.
 */
public interface VehicleRepositoryPort {

    Vehicle save(Vehicle vehicle);

    Optional<Vehicle> findById(UUID id);

    Optional<Vehicle> findByLicensePlate(String licensePlate);

    boolean existsByLicensePlate(String licensePlate);

    PageResult<Vehicle> findAll(PageQuery query);

    List<Vehicle> findByOwnerId(UUID ownerId);

    List<Vehicle> findByCityIgnoreCase(String city);

    boolean deleteById(UUID id);
}