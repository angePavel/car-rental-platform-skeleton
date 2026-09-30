package com.carrental.platform.booking.adapter.in.web;

import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import com.carrental.platform.booking.adapter.in.web.dto.BookingResponse;
import com.carrental.platform.booking.application.port.in.BookingQueryUseCase;
import com.carrental.platform.booking.application.port.in.CancelBookingUseCase;
import com.carrental.platform.booking.application.port.in.ConfirmBookingUseCase;
import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.port.in.CreateBookingUseCase;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.model.Booking;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final CreateBookingUseCase createBookingUseCase;
    private final CancelBookingUseCase cancelBookingUseCase;
    private final BookingQueryUseCase bookingQueryUseCase;
    private final ConfirmBookingUseCase confirmBookingUseCase;   // ← champ

    private final BookingWebMapper mapper;

    public BookingController(CreateBookingUseCase createBookingUseCase,
                             CancelBookingUseCase cancelBookingUseCase,
                             ConfirmBookingUseCase confirmBookingUseCase,
                             BookingQueryUseCase bookingQueryUseCase,
                             BookingWebMapper mapper) {
        this.createBookingUseCase = createBookingUseCase;
        this.cancelBookingUseCase = cancelBookingUseCase;
        this.confirmBookingUseCase = confirmBookingUseCase;
        this.bookingQueryUseCase = bookingQueryUseCase;
        this.mapper = mapper;
    }

    /**
     * POST /api/bookings
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        CreateBookingCommand command = mapper.toCommand(request);
        Booking created = createBookingUseCase.createBooking(command);
        BookingResponse response = mapper.toResponse(created);

        URI location = URI.create("/api/bookings/" + response.id());
        return ResponseEntity.created(location).body(response);
    }


    /**
     * PATCH /api/bookings/{id}/confirm
     */
    @PatchMapping("/{id}/confirm")
    public BookingResponse confirmBooking(@PathVariable UUID id) {
        Booking confirmed = confirmBookingUseCase.confirmBooking(id);
        return mapper.toResponse(confirmed);
    }

    /**
     * PATCH /api/bookings/{id}/cancel
     */
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancelBooking(@PathVariable UUID id) {
        Booking cancelled = cancelBookingUseCase.cancelBooking(id);
        return mapper.toResponse(cancelled);
    }

    /**
     * GET /api/bookings/{id}
     */
    @GetMapping("/{id}")
    public BookingResponse getBookingById(@PathVariable UUID id) {
        Booking booking = bookingQueryUseCase.findById(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        return mapper.toResponse(booking);
    }

    /**
     * GET /api/bookings
     */
    @GetMapping
    public List<BookingResponse> getAllBookings(
            @RequestParam(required = false) UUID renterId,
            @RequestParam(required = false) UUID vehicleId) {

        List<Booking> bookings;
        if (renterId != null) {
            bookings = bookingQueryUseCase.findByRenterId(renterId);
        } else if (vehicleId != null) {
            bookings = bookingQueryUseCase.findByVehicleId(vehicleId);
        } else {
            bookings = bookingQueryUseCase.findAll();
        }

        return bookings.stream().map(mapper::toResponse).toList();
    }
}