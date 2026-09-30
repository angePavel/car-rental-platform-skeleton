package com.carrental.platform.booking.adapter.in.web.dto;

import com.carrental.platform.booking.domain.model.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        UUID vehicleId,
        UUID renterId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalPrice,
        BookingStatus status,
        long durationInDays
) {}