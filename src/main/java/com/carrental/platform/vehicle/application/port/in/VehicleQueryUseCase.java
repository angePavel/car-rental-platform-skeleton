package com.carrental.platform.vehicle.application.port.in;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.vehicle.domain.model.Vehicle;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cas d'utilisation de LECTURE.
 * Ce port sera utilisé par :
 *  - le VehicleController (API REST)
 *  - d'AUTRES modules (booking, search...) via un adapter inter-modules
 */
public interface VehicleQueryUseCase {

    Optional<Vehicle> findById(UUID id);

    PageResult<Vehicle> findAll(PageQuery query);

    List<Vehicle> findByOwnerId(UUID ownerId);

    List<Vehicle> findByCity(String city);

    /**
     * Vérifie qu'un véhicule existe et est disponible à la location.
     * Cas d'usage inter-modules typique pour le module booking.
     */
    boolean isAvailable(UUID vehicleId);
}