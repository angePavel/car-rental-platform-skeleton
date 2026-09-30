package com.carrental.platform.booking.domain.event;

import java.util.UUID;

public record BookingConfirmedEvent(
        UUID bookingId,
        UUID vehicleId,
        UUID renterId
) {}