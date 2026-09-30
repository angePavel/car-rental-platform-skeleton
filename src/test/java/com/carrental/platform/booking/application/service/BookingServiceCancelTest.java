package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.service.fake.*;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.exception.InvalidBookingStateException;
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

@DisplayName("BookingService - CancelBookingUseCase")
class BookingServiceCancelTest {

    private FakeBookingRepository bookingRepository;
    private FakeEventPublisher eventPublisher;
    private BookingService bookingService;
    private UUID validRenterId;
    private UUID validVehicleId;

    @BeforeEach
    void setUp() {
        bookingRepository = new FakeBookingRepository();
        FakeVehicleLookup vehicleLookup = new FakeVehicleLookup();
        FakeUserLookup userLookup = new FakeUserLookup();
        eventPublisher = new FakeEventPublisher();
        bookingService = new BookingService(bookingRepository, vehicleLookup, userLookup, eventPublisher);

        validRenterId = UUID.randomUUID();
        validVehicleId = UUID.randomUUID();
        userLookup.registerRenter(validRenterId);
        vehicleLookup.registerAvailableVehicle(validVehicleId, new BigDecimal("50.00"), UUID.randomUUID());
    }

    @Test
    @DisplayName("Doit annuler une réservation PENDING dans le futur")
    void should_cancel_future_pending_booking() {
        Booking created = bookingService.createBooking(new CreateBookingCommand(
                validVehicleId, validRenterId,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        ));

        Booking cancelled = bookingService.cancelBooking(created.id());

        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
    }
    @Test
    @DisplayName("Doit publier BookingCancelledEvent")
    void should_publish_cancelled_event() {
        Booking created = bookingService.createBooking(new CreateBookingCommand(
                validVehicleId, validRenterId,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        ));
        eventPublisher.clear();   // on efface l'event de création

        bookingService.cancelBooking(created.id());

        assertThat(eventPublisher.hasPublishedEventOfType(BookingCancelledEvent.class)).isTrue();
    }

    @Test
    @DisplayName("Doit lever BookingNotFoundException pour un ID inconnu")
    void should_throw_for_unknown_booking() {
        assertThatThrownBy(() -> bookingService.cancelBooking(UUID.randomUUID()))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    @DisplayName("Doit refuser d'annuler une réservation déjà annulée")
    void should_reject_cancelling_cancelled_booking() {
        Booking created = bookingService.createBooking(new CreateBookingCommand(
                validVehicleId, validRenterId,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        ));
        bookingService.cancelBooking(created.id());

        var bookingId = created.id();

        assertThatThrownBy(() -> bookingService.cancelBooking(bookingId))
                .isInstanceOf(InvalidBookingStateException.class);
    }
}