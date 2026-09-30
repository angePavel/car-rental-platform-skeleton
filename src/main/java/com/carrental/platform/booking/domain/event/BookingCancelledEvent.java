package com.carrental.platform.booking.domain.event;

import java.util.UUID;

public record BookingCancelledEvent(
        UUID bookingId,
        UUID vehicleId,
        UUID renterId
) {}