package com.carrental.platform.payment.application.port.out;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de sortie : besoin du module payment vis-à-vis du module booking.
 * ⚠️ Défini par PAYMENT. Utilisé par un adapter qui appellera
 * BookingQueryUseCase (API publique de booking).
 */
public interface BookingLookupPort {

    /**
     * Vérifie que la réservation existe et qu'elle est dans un état payable.
     */
    boolean isPayable(UUID bookingId);

    /**
     * Récupère le montant total de la réservation.
     */
    Optional<BigDecimal> getTotalPrice(UUID bookingId);

    /**
     * Récupère l'ID du locataire (qui paie).
     */
    Optional<UUID> getRenterId(UUID bookingId);
}