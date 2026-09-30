package com.carrental.platform.vehicle.adapter.in.web.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO entrant pour POST /api/vehicles.
 *  Spécifique à l'API HTTP. Ne jamais faire fuiter dans le domaine.
 */
public record CreateVehicleRequest(

        @NotNull(message = "L'ID du propriétaire est obligatoire")
        UUID ownerId,

        @NotBlank(message = "La marque est obligatoire")
        @Size(max = 50)
        String brand,

        @NotBlank(message = "Le modèle est obligatoire")
        @Size(max = 50)
        String model,

        @Min(value = 1900, message = "Année invalide")
        @Max(value = 2100, message = "Année invalide")
        int year,

        @NotBlank(message = "La plaque d'immatriculation est obligatoire")
        @Size(max = 20)
        String licensePlate,

        @NotNull(message = "Le prix journalier est obligatoire")
        @DecimalMin(value = "0.01", message = "Le prix doit être strictement positif")
        BigDecimal dailyPrice,

        @NotBlank(message = "La ville est obligatoire")
        @Size(max = 100)
        String city,

        @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0")
        double latitude,

        @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0")
        double longitude
) {}