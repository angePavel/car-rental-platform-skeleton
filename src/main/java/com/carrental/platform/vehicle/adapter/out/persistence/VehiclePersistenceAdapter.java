package com.carrental.platform.vehicle.adapter.out.persistence;

import com.carrental.platform.shared.adapter.out.persistence.ConstraintViolations;
import com.carrental.platform.shared.adapter.out.persistence.SpringDataPages;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.vehicle.application.port.out.VehicleRepositoryPort;
import com.carrental.platform.vehicle.domain.exception.LicensePlateAlreadyUsedException;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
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

    /** Tri stable, obligatoire pour une pagination fiable. */
    private static final Sort SORT = Sort.by("brand", "model", "id");

    private final VehicleJpaRepository jpaRepository;
    private final VehiclePersistenceMapper mapper;

    public VehiclePersistenceAdapter(VehicleJpaRepository jpaRepository,
                                     VehiclePersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    /**
     * ⚠️ saveAndFlush (et non save) : on force l'INSERT/UPDATE maintenant, pour que
     * une violation de contrainte éclate ICI et soit traduite en exception métier,
     * au lieu d'éclater plus tard au commit sous forme d'erreur technique (500).
     */
    @Override
    public Vehicle save(Vehicle vehicle) {
        try {
            VehicleEntity saved = jpaRepository.saveAndFlush(mapper.toEntity(vehicle));
            return mapper.toDomain(saved);
        } catch (DataIntegrityViolationException e) {
            if (ConstraintViolations.isViolationOf(e, "vehicles_license_plate_key")) {
                throw new LicensePlateAlreadyUsedException(vehicle.licensePlate());
            }
            throw e;
        }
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
    public PageResult<Vehicle> findAll(PageQuery query) {
        return SpringDataPages.toPageResult(
                jpaRepository.findAll(SpringDataPages.toPageable(query, SORT)),
                mapper::toDomain);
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
