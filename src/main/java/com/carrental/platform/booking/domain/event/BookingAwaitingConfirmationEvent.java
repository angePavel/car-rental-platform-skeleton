package com.carrental.platform.booking.domain.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Les fonds du locataire sont bloqués : la demande attend la confirmation du propriétaire,
 * avant {@code confirmationDeadline}.
 */
public record BookingAwaitingConfirmationEvent(
        UUID bookingId,
        UUID vehicleId,
        UUID renterId,
        UUID ownerId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalPrice,
        Instant confirmationDeadline
) {}
