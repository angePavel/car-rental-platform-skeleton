package com.carrental.platform.booking.adapter.in.web.dto;

import com.carrental.platform.booking.domain.model.BookingStatus;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * @param paymentUrl           page de paiement : uniquement dans la réponse de création, tant que le paiement est attendu
 * @param paymentDeadline      le locataire doit avoir payé avant (statut AWAITING_PAYMENT)
 * @param confirmationDeadline le propriétaire doit avoir confirmé avant (statut PENDING)
 */
public record BookingResponse(
        UUID id,
        UUID vehicleId,
        UUID renterId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalPrice,
        BookingStatus status,
        long durationInDays,
        URI paymentUrl,
        Instant paymentDeadline,
        Instant confirmationDeadline
) {}
