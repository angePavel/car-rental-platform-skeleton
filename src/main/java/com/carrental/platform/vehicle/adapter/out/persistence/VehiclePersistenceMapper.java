package com.carrental.platform.vehicle.adapter.out.persistence;

import com.carrental.platform.vehicle.domain.model.Vehicle;
import org.springframework.stereotype.Component;

/**
 * Mapper Domaine ↔ Entity JPA.
 *
 * ⚠️ Ce mapper est le SEUL endroit où les deux mondes se rencontrent.
 */
@Component
public class VehiclePersistenceMapper {

    /**
     * Domaine → Entity (avant un save).
     */
    public VehicleEntity toEntity(Vehicle vehicle) {
        if (vehicle == null) {
            return null;
        }
        return VehicleEntity.builder()
                .id(vehicle.id())
                .ownerId(vehicle.ownerId())
                .brand(vehicle.brand())
                .model(vehicle.model())
                .year(vehicle.year())
                .licensePlate(vehicle.licensePlate())
                .dailyPrice(vehicle.dailyPrice())
                .city(vehicle.city())
                .latitude(vehicle.latitude())
                .longitude(vehicle.longitude())
                .status(vehicle.status())
                // ⚠️ On ne touche PAS version : Hibernate le gère
                .build();
    }

    /**
     * Entity → Domaine (après find/save).
     */
    public Vehicle toDomain(VehicleEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Vehicle(
                entity.getId(),
                entity.getOwnerId(),
                entity.getBrand(),
                entity.getModel(),
                entity.getYear(),
                entity.getLicensePlate(),
                entity.getDailyPrice(),
                entity.getCity(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getStatus()
        );
    }
}