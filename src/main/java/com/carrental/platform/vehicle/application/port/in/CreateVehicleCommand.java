package com.carrental.platform.vehicle.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Commande applicative pour créer un véhicule.
 */
public record CreateVehicleCommand(
        UUID ownerId,
        String brand,
        String model,
        int year,
        String licensePlate,
        BigDecimal dailyPrice,
        String city,
        double latitude,
        double longitude
) {}
