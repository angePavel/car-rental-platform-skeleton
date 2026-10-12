package com.carrental.platform.booking.adapter.in.web;

import com.carrental.platform.booking.adapter.in.web.dto.BookingResponse;
import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import com.carrental.platform.booking.application.port.in.BookingQueryUseCase;
import com.carrental.platform.booking.application.port.in.CancelBookingUseCase;
import com.carrental.platform.booking.application.port.in.ConfirmBookingUseCase;
import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.port.in.CreateBookingUseCase;
import com.carrental.platform.booking.application.port.in.CreatedBooking;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.shared.adapter.in.web.PageResponse;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import jakarta.validation.Valid;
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
     * Crée la réservation (créneau tenu) et renvoie dans paymentUrl la page où le locataire
     * doit payer avant paymentDeadline. Les fonds seront bloqués, débités à la confirmation.
     */
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        CreateBookingCommand command = mapper.toCommand(request);
        CreatedBooking created = createBookingUseCase.createBooking(command);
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
     * Paginé : ?page=0&size=20 (size max {@value PageQuery#MAX_SIZE}).
     */
    @GetMapping
    public PageResponse<BookingResponse> getAllBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageQuery.DEFAULT_SIZE) int size) {
        return PageResponse.from(bookingQueryUseCase.findAll(new PageQuery(page, size)), mapper::toResponse);
    }

    /**
     * GET /api/bookings?renterId=xxx
     */
    @GetMapping(params = "renterId")
    public List<BookingResponse> getBookingsByRenter(@RequestParam UUID renterId) {
        return bookingQueryUseCase.findByRenterId(renterId).stream().map(mapper::toResponse).toList();
    }

    /**
     * GET /api/bookings?vehicleId=xxx
     */
    @GetMapping(params = "vehicleId")
    public List<BookingResponse> getBookingsByVehicle(@RequestParam UUID vehicleId) {
        return bookingQueryUseCase.findByVehicleId(vehicleId).stream().map(mapper::toResponse).toList();
    }
}