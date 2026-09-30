package com.carrental.platform.booking.application.port.in;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Commande applicative pour créer une réservation.
 */
public record CreateBookingCommand(
        UUID vehicleId,
        UUID renterId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        UUID clientRequestId       // ← idempotence (fourni par le client)
) {}