package com.carrental.platform.booking.application.port.in;

import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingQueryUseCase {

    Optional<Booking> findById(UUID id);

    PageResult<Booking> findAll(PageQuery query);

    List<Booking> findByRenterId(UUID renterId);

    List<Booking> findByVehicleId(UUID vehicleId);
}