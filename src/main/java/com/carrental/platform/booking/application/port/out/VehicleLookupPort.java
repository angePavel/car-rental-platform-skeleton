package com.carrental.platform.booking.application.port.out;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de sortie : besoin du module booking vis-à-vis du module vehicle.
 *
 * ⚠️ Défini par BOOKING (c'est SON besoin). L'implémentation appellera
 * le port IN de vehicle (VehicleQueryUseCase).
 */
public interface VehicleLookupPort {

    /**
     * Vérifie qu'un véhicule existe ET est disponible à la location.
     */
    boolean canBeRented(UUID vehicleId);

    /**
     * Récupère le prix journalier d'un véhicule (pour calculer le total).
     */
    Optional<BigDecimal> getDailyPrice(UUID vehicleId);

    /**
     * Récupère l'ID du propriétaire (utile pour les notifications futures).
     */
    Optional<UUID> getOwnerId(UUID vehicleId);
}