package com.carrental.platform.vehicle.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository technique Spring Data JPA.
 * INTERNE à l'adapter de persistance. Ne doit jamais fuiter.
 */
@Repository
public interface VehicleJpaRepository extends JpaRepository<VehicleEntity, UUID> {

    Optional<VehicleEntity> findByLicensePlate(String licensePlate);

    boolean existsByLicensePlate(String licensePlate);

    List<VehicleEntity> findByOwnerId(UUID ownerId);

    /**
     * ⚠️ "IgnoreCase" est un mot-clé Spring Data qui génère :
     * WHERE LOWER(city) = LOWER(?)
     */
    List<VehicleEntity> findByCityIgnoreCase(String city);
}
