package com.carrental.platform.vehicle.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record Vehicle(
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
) {
    // Vérifie si le véhicule est disponible pour une location
    public boolean isAvailable() {
        return this.status == VehicleStatus.AVAILABLE;
    }

    // Vérifie si le prix est cohérent
    public boolean hasValidPrice() {
        return this.dailyPrice != null && this.dailyPrice.signum() > 0;

    }

    // Vérifie que l'année est plausible
    public boolean hasValidYear() {
        int currentYear = java.time.Year.now().getValue();
        return this.year >= 1900 && this.year <= currentYear + 1;
    }

    /**
     * Les coordonnées GPS sont-elles valides ?
     */
    public boolean hasValidCoordinates() {
        return this.latitude >= -90 && this.latitude <= 90
                && this.longitude >= -180 && this.longitude <= 180;
    }

    /**
     * Description courte pour les logs / affichage.
     */
    public String shortDescription() {
        return brand + " " + model + " (" + year + ") - " + licensePlate;
    }

    // ================================================================
    // Méthodes "avec..." pour créer des copies modifiées (immutables)
    // ================================================================

    public Vehicle withStatus(VehicleStatus newStatus) {
        return new Vehicle(id, ownerId, brand, model, year, licensePlate,
                dailyPrice, city, latitude, longitude, newStatus);
    }

    public Vehicle withDailyPrice(BigDecimal newPrice) {
        return new Vehicle(id, ownerId, brand, model, year, licensePlate,
                newPrice, city, latitude, longitude, status);
    }
}
