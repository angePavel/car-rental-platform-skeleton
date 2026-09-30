package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.service.fake.*;
import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.exception.InvalidBookingDatesException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("BookingService - ConfirmBookingUseCase")
class BookingServiceConfirmTest {

    private FakeBookingRepository bookingRepository;
    private FakeEventPublisher eventPublisher;
    private BookingService bookingService;
    private UUID validRenterId;
    private UUID validVehicleId;

    @BeforeEach
    void setUp() {
        bookingRepository = new FakeBookingRepository();
        eventPublisher = new FakeEventPublisher();
        FakeVehicleLookup vehicleLookup = new FakeVehicleLookup();
        FakeUserLookup userLookup = new FakeUserLookup();
        bookingService = new BookingService(bookingRepository, vehicleLookup, userLookup, eventPublisher);

        validRenterId = UUID.randomUUID();
        validVehicleId = UUID.randomUUID();
        userLookup.registerRenter(validRenterId);
        vehicleLookup.registerAvailableVehicle(validVehicleId, new BigDecimal("50.00"), UUID.randomUUID());
    }

    @Test
    @DisplayName("Doit confirmer une réservation PENDING")
    void should_confirm_pending_booking() {
        Booking created = bookingService.createBooking(new CreateBookingCommand(
                validVehicleId, validRenterId,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        ));

        Booking confirmed = bookingService.confirmBooking(created.id());

        assertThat(confirmed.status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("Doit publier BookingConfirmedEvent")
    void should_publish_confirmed_event() {
        Booking created = bookingService.createBooking(new CreateBookingCommand(
                validVehicleId, validRenterId,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        ));
        eventPublisher.clear();

        bookingService.confirmBooking(created.id());

        assertThat(eventPublisher.hasPublishedEventOfType(BookingConfirmedEvent.class)).isTrue();
    }

    @Test
    @DisplayName("Doit lever BookingNotFoundException pour un ID inconnu")
    void should_throw_for_unknown_booking() {
        var uuid = UUID.randomUUID();
        assertThatThrownBy(() -> bookingService.confirmBooking(uuid))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    @DisplayName("Doit refuser de confirmer une réservation déjà annulée")
    void should_reject_confirming_cancelled_booking() {
        Booking created = bookingService.createBooking(new CreateBookingCommand(
                validVehicleId, validRenterId,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        ));
        bookingService.cancelBooking(created.id());

        var bookingId = created.id();

        assertThatThrownBy(() -> bookingService.confirmBooking(bookingId))
                .isInstanceOf(InvalidBookingDatesException.class);
    }
}