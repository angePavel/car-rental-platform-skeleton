package com.carrental.platform.booking.domain.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Événement métier publié après la création réussie d'une réservation.
 * ⚠️ C'est un RECORD IMMUABLE. Un événement ne change JAMAIS.
 * Il capture l'état à un instant T.
 * ⚠️ Convention de nommage : TOUJOURS au PASSÉ. Un événement est un FAIT
 * qui s'est déjà produit. "BookingCreated" (pas "CreateBooking").
 */
public record BookingCreatedEvent(
        UUID bookingId,
        UUID vehicleId,
        UUID renterId,
        UUID vehicleOwnerId,        // ← utile pour notifier le propriétaire
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalPrice
) {}