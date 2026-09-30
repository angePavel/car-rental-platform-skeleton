package com.carrental.platform.vehicle.application.service;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.vehicle.application.port.in.CreateVehicleCommand;
import com.carrental.platform.vehicle.application.port.in.CreateVehicleUseCase;
import com.carrental.platform.vehicle.application.port.in.VehicleQueryUseCase;
import com.carrental.platform.vehicle.application.port.out.UserLookupPort;
import com.carrental.platform.vehicle.application.port.out.VehicleRepositoryPort;
import com.carrental.platform.vehicle.domain.exception.InvalidOwnerException;
import com.carrental.platform.vehicle.domain.exception.LicensePlateAlreadyUsedException;
import com.carrental.platform.vehicle.domain.exception.VehicleValidationException;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import com.carrental.platform.vehicle.domain.model.VehicleStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implémentation des cas d'utilisation du module vehicle.
 *
 * Orchestre :
 *   - le domaine (règles métier)
 *   - les ports OUT (persistance + communication inter-modules)
 *
 * ⚠️ Aucun détail technique : ni SQL, ni HTTP, ni JPA.
 */
@Service
public class VehicleService implements CreateVehicleUseCase, VehicleQueryUseCase {

    private final VehicleRepositoryPort vehicleRepository;
    private final UserLookupPort userLookup;

    public VehicleService(VehicleRepositoryPort vehicleRepository,
                          UserLookupPort userLookup) {
        this.vehicleRepository = vehicleRepository;
        this.userLookup = userLookup;
    }

    // ================================================================
    // CreateVehicleUseCase
    // ================================================================

    @Override
    @Transactional
    public Vehicle createVehicle(CreateVehicleCommand command) {

        // 1. Vérifier le propriétaire (appel inter-modules)
        if (!userLookup.canOwnVehicle(command.ownerId())) {
            throw new InvalidOwnerException(command.ownerId());
        }

        // 2. Vérifier l'unicité de la plaque
        if (vehicleRepository.existsByLicensePlate(command.licensePlate())) {
            throw new LicensePlateAlreadyUsedException(command.licensePlate());
        }

        // 3. Créer l'objet métier (statut initial = AVAILABLE)
        Vehicle newVehicle = new Vehicle(
                null,                       // ID généré par la persistance
                command.ownerId(),
                command.brand(),
                command.model(),
                command.year(),
                command.licensePlate(),
                command.dailyPrice(),
                command.city(),
                command.latitude(),
                command.longitude(),
                VehicleStatus.AVAILABLE
        );

        // 4. Valider les invariants métier
        validateVehicle(newVehicle);

        // 5. Persister
        return vehicleRepository.save(newVehicle);
    }

    private void validateVehicle(Vehicle vehicle) {
        if (!vehicle.hasValidYear()) {
            throw new VehicleValidationException(
                    "Année invalide : " + vehicle.year() + " (doit être entre 1900 et l'année prochaine)"
            );
        }
        if (!vehicle.hasValidPrice()) {
            throw new VehicleValidationException(
                    "Prix journalier invalide : " + vehicle.dailyPrice()
            );
        }
        if (!vehicle.hasValidCoordinates()) {
            throw new VehicleValidationException(
                    "Coordonnées GPS invalides : (" + vehicle.latitude() + ", " + vehicle.longitude() + ")"
            );
        }
    }

    // ================================================================
    // VehicleQueryUseCase
    // ================================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Vehicle> findById(UUID id) {
        return vehicleRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Vehicle> findAll(PageQuery query) {
        return vehicleRepository.findAll(query);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Vehicle> findByOwnerId(UUID ownerId) {
        return vehicleRepository.findByOwnerId(ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Vehicle> findByCity(String city) {
        return vehicleRepository.findByCityIgnoreCase(city);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAvailable(UUID vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .map(Vehicle::isAvailable)   // méthode métier du domaine
                .orElse(false);
    }
}