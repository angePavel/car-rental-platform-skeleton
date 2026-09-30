package com.carrental.platform.booking.application.port.in;

import com.carrental.platform.booking.domain.model.Booking;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingQueryUseCase {

    Optional<Booking> findById(UUID id);

    List<Booking> findAll();

    List<Booking> findByRenterId(UUID renterId);

    List<Booking> findByVehicleId(UUID vehicleId);
}