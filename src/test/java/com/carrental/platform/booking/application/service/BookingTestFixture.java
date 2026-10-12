package com.carrental.platform.booking.application.service;

import com.carrental.platform.MutableClock;
import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.port.in.CreatedBooking;
import com.carrental.platform.booking.application.service.fake.FakeBookingPayment;
import com.carrental.platform.booking.application.service.fake.FakeBookingRepository;
import com.carrental.platform.booking.application.service.fake.FakeEventPublisher;
import com.carrental.platform.booking.application.service.fake.FakeUserLookup;
import com.carrental.platform.booking.application.service.fake.FakeVehicleLookup;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.FullRefundPolicy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Assemble les services du module booking avec des faux adaptateurs et une horloge pilotable.
 */
class BookingTestFixture {

    static final Duration PAYMENT_WINDOW = Duration.ofHours(1);
    static final Duration OWNER_WINDOW = Duration.ofHours(48);

    final MutableClock clock = MutableClock.fixed();
    final FakeBookingRepository repository = new FakeBookingRepository();
    final FakeVehicleLookup vehicleLookup = new FakeVehicleLookup();
    final FakeUserLookup userLookup = new FakeUserLookup();
    final FakeBookingPayment payment = new FakeBookingPayment();
    final FakeEventPublisher events = new FakeEventPublisher();
    final BookingDeadlines deadlines = new BookingDeadlines(PAYMENT_WINDOW, OWNER_WINDOW);

    final BookingService bookingService = new BookingService(
            repository, vehicleLookup, userLookup, payment, deadlines, events, clock);
    final BookingLifecycleService lifecycle = new BookingLifecycleService(
            repository, vehicleLookup, payment, new FullRefundPolicy(), deadlines, events, clock);

    final UUID renterId = UUID.randomUUID();
    final UUID vehicleId = UUID.randomUUID();
    final UUID ownerId = UUID.randomUUID();

    BookingTestFixture() {
        userLookup.registerRenter(renterId);
        vehicleLookup.registerAvailableVehicle(vehicleId, new BigDecimal("50.00"), ownerId);
    }

    LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /**
     * Réservation de 2 jours pile (100 €), qui commence dans 5 jours : assez loin pour que
     * l'échéance de 48 h du propriétaire tombe AVANT le début de la location.
     */
    CreateBookingCommand command() {
        LocalDateTime start = now().plusDays(5);
        return new CreateBookingCommand(vehicleId, renterId, start, start.plusDays(2), UUID.randomUUID());
    }

    CreatedBooking create() {
        return bookingService.createBooking(command());
    }

    /** Réservation dont l'empreinte est posée : elle attend le propriétaire. */
    Booking awaitingOwner() {
        UUID id = create().booking().id();
        lifecycle.onPaymentAuthorized(id);
        events.clear();
        return booking(id);
    }

    Booking confirmed() {
        Booking booking = awaitingOwner();
        lifecycle.confirmBooking(booking.id());
        events.clear();
        return booking(booking.id());
    }

    Booking booking(UUID id) {
        return repository.findById(id).orElseThrow();
    }
}
