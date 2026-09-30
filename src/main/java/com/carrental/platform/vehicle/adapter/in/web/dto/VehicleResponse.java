package com.carrental.platform.vehicle.adapter.in.web.dto;

import com.carrental.platform.vehicle.domain.model.VehicleStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO sortant pour les réponses HTTP.
 */
public record VehicleResponse(
        UUID id,
        UUID ownerId,
        String brand,
        String model,
        int year,
        String licensePlate,
        BigDecimal dailyPrice,
        String city,
        double latitude,
        double longitude,
        VehicleStatus status
) {}