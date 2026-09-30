package com.carrental.platform.booking.adapter.in.web;

import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import com.carrental.platform.booking.adapter.in.web.dto.BookingResponse;
import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.domain.model.Booking;
import org.springframework.stereotype.Component;

@Component
public class BookingWebMapper {

    public CreateBookingCommand toCommand(CreateBookingRequest request) {
        return new CreateBookingCommand(
                request.vehicleId(),
                request.renterId(),
                request.startDate(),
                request.endDate(),
                request.clientRequestId()
        );
    }

    public BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.id(),
                booking.vehicleId(),
                booking.renterId(),
                booking.startDate(),
                booking.endDate(),
                booking.totalPrice(),
                booking.status(),
                booking.getDurationInDays()
        );
    }
}