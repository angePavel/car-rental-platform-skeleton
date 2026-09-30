package com.carrental.platform.vehicle.application.port.in;

import com.carrental.platform.vehicle.domain.model.Vehicle;

/**
 * Cas d'utilisation : créer un véhicule.
 */
public interface CreateVehicleUseCase {

    /**
     * @throws com.carrental.platform.vehicle.domain.exception.VehicleValidationException
     *         si une règle métier n'est pas respectée (prix, année, coordonnées...)
     * @throws com.carrental.platform.vehicle.domain.exception.LicensePlateAlreadyUsedException
     *         si la plaque existe déjà
     * @throws com.carrental.platform.vehicle.domain.exception.InvalidOwnerException
     *         si le propriétaire n'existe pas ou ne peut pas posséder de véhicule
     */
    Vehicle createVehicle(CreateVehicleCommand command);
}