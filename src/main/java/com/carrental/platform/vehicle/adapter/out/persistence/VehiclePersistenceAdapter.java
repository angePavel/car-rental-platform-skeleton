package com.carrental.platform.vehicle.adapter.out.persistence;

import com.carrental.platform.vehicle.application.port.out.VehicleRepositoryPort;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter de persistance : implémente VehicleRepositoryPort en utilisant
 * Spring Data JPA + VehiclePersistenceMapper.
 * ⚠️ C'est le SEUL point d'entrée vers la base pour le module vehicle.
 */
@Component
public class VehiclePersistenceAdapter implements VehicleRepositoryPort {

    private final VehicleJpaRepository jpaRepository;
    private final VehiclePersistenceMapper mapper;

    public VehiclePersistenceAdapter(VehicleJpaRepository jpaRepository,
                                     VehiclePersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        VehicleEntity entity = mapper.toEntity(vehicle);
        VehicleEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Vehicle> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Vehicle> findByLicensePlate(String licensePlate) {
        return jpaRepository.findByLicensePlate(licensePlate).map(mapper::toDomain);
    }

    @Override
    public boolean existsByLicensePlate(String licensePlate) {
        return jpaRepository.existsByLicensePlate(licensePlate);
    }

    @Override
    public List<Vehicle> findAll() {
        return jpaRepository.findAll()
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Vehicle> findByOwnerId(UUID ownerId) {
        return jpaRepository.findByOwnerId(ownerId)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Vehicle> findByCityIgnoreCase(String city) {
        return jpaRepository.findByCityIgnoreCase(city)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) {
            return false;
        }
        jpaRepository.deleteById(id);
        return true;
    }
}
