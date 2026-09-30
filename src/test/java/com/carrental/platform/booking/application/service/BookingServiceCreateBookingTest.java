package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.service.fake.*;
import com.carrental.platform.booking.domain.event.BookingCreatedEvent;
import com.carrental.platform.booking.domain.exception.*;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("BookingService - CreateBookingUseCase")
class BookingServiceCreateBookingTest {

    private FakeBookingRepository bookingRepository;
    private FakeVehicleLookup vehicleLookup;
    private FakeEventPublisher eventPublisher;
    private FakeUserLookup userLookup;
    private BookingService bookingService;

    private UUID validRenterId;
    private UUID validVehicleId;

    @BeforeEach
    void setUp() {
        bookingRepository = new FakeBookingRepository();
        vehicleLookup = new FakeVehicleLookup();
        userLookup = new FakeUserLookup();
        eventPublisher = new FakeEventPublisher();
        bookingService = new BookingService(bookingRepository, vehicleLookup, userLookup, eventPublisher);

        validRenterId = UUID.randomUUID();
        validVehicleId = UUID.randomUUID();
        userLookup.registerRenter(validRenterId);
        vehicleLookup.registerAvailableVehicle(validVehicleId, new BigDecimal("50.00"), UUID.randomUUID());
    }

    private CreateBookingCommand defaultCommand() {
        return new CreateBookingCommand(
                validVehicleId,
                validRenterId,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(3),
                UUID.randomUUID()
        );
    }

    @Nested
    @DisplayName("Création réussie")
    class SuccessfulCreation {

        @Test
        @DisplayName("Doit créer une réservation en PENDING avec prix calculé")
        void should_create_booking_in_pending() {
            Booking created = bookingService.createBooking(defaultCommand());

            assertThat(created.id()).isNotNull();
            assertThat(created.status()).isEqualTo(BookingStatus.PENDING);
            assertThat(created.totalPrice()).isEqualByComparingTo(new BigDecimal("100.00")); // 50 × 2 jours
        }

        @Test
        @DisplayName("Doit calculer correctement le prix pour 3 jours")
        void should_compute_price_for_3_days() {
            CreateBookingCommand command = new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    LocalDateTime.now().plusDays(1),
                    LocalDateTime.now().plusDays(4),   // 3 jours
                    UUID.randomUUID()
            );

            Booking created = bookingService.createBooking(command);
            assertThat(created.totalPrice()).isEqualByComparingTo(new BigDecimal("150.00"));
        }
    }

    @Nested
    @DisplayName("Publication d'événement")
    class EventPublication {

        @Test
        @DisplayName("Doit publier BookingCreatedEvent avec les bons champs")
        void should_publish_booking_created_event() {
            CreateBookingCommand command = defaultCommand();
            Booking created = bookingService.createBooking(command);

            assertThat(eventPublisher.hasPublishedEventOfType(BookingCreatedEvent.class)).isTrue();

            BookingCreatedEvent event = eventPublisher.getLastEventOfType(BookingCreatedEvent.class);
            assertThat(event.bookingId()).isEqualTo(created.id());
            assertThat(event.vehicleId()).isEqualTo(validVehicleId);
            assertThat(event.renterId()).isEqualTo(validRenterId);
            assertThat(event.totalPrice()).isEqualByComparingTo(created.totalPrice());
        }
    }

    @Nested
    @DisplayName("Idempotence")
    class Idempotency {

        @Test
        @DisplayName("Doit retourner la même réservation pour un clientRequestId identique")
        void should_return_same_booking_for_duplicate_request() {
            CreateBookingCommand command = defaultCommand();

            Booking first = bookingService.createBooking(command);
            Booking second = bookingService.createBooking(command);

            assertThat(second.id()).isEqualTo(first.id());
            assertThat(bookingRepository.findAll()).hasSize(1);
        }

        @Test
        @DisplayName("Doit rejeter un clientRequestId réutilisé pour d'autres dates")
        void should_reject_reused_client_request_id_with_different_payload() {
            CreateBookingCommand first = defaultCommand();
            bookingService.createBooking(first);

            CreateBookingCommand other = new CreateBookingCommand(
                    first.vehicleId(), first.renterId(),
                    first.startDate().plusDays(7), first.endDate().plusDays(7),
                    first.clientRequestId()   // ← même clé, autre demande
            );

            assertThatThrownBy(() -> bookingService.createBooking(other))
                    .isInstanceOf(IdempotencyKeyReusedException.class);
            assertThat(bookingRepository.findAll()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Validation des dates")
    class DateValidation {

        @Test
        @DisplayName("Doit rejeter si fin <= début")
        void should_reject_if_end_before_start() {
            LocalDateTime start = LocalDateTime.now().plusDays(2);
            CreateBookingCommand command = new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    start, start.minusHours(1),
                    UUID.randomUUID()
            );

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(InvalidBookingDatesException.class);
        }

        @Test
        @DisplayName("Doit rejeter si la date de début est dans le passé")
        void should_reject_if_start_in_past() {
            CreateBookingCommand command = new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    LocalDateTime.now().minusHours(1),
                    LocalDateTime.now().plusDays(2),
                    UUID.randomUUID()
            );

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(InvalidBookingDatesException.class);
        }
    }

    @Nested
    @DisplayName("Locataire invalide")
    class InvalidRenter {

        @Test
        @DisplayName("Doit lever RenterCannotRentException")
        void should_throw_when_renter_cannot_rent() {
            UUID invalidRenter = UUID.randomUUID();
            CreateBookingCommand command = new CreateBookingCommand(
                    validVehicleId, invalidRenter,
                    LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                    UUID.randomUUID()
            );

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(RenterCannotRentException.class);
        }
    }

    @Nested
    @DisplayName("Véhicule non disponible")
    class VehicleNotAvailable {

        @Test
        @DisplayName("Doit lever VehicleNotAvailableException si le véhicule n'est pas disponible")
        void should_throw_when_vehicle_unavailable() {
            UUID unavailableVehicle = UUID.randomUUID();
            vehicleLookup.registerUnavailableVehicle(unavailableVehicle, new BigDecimal("50.00"), UUID.randomUUID());

            CreateBookingCommand command = new CreateBookingCommand(
                    unavailableVehicle, validRenterId,
                    LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                    UUID.randomUUID()
            );

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(VehicleNotAvailableException.class);
        }
    }

    @Nested
    @DisplayName("Chevauchement")
    class Overlap {

        @Test
        @DisplayName("Doit rejeter une réservation qui chevauche une existante")
        void should_reject_overlapping_booking() {
            // Première réservation : J+1 → J+3
            bookingService.createBooking(new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(3),
                    UUID.randomUUID()
            ));

            // Deuxième réservation qui chevauche : J+2 → J+4
            CreateBookingCommand overlapping = new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(4),
                    UUID.randomUUID()
            );

            assertThatThrownBy(() -> bookingService.createBooking(overlapping))
                    .isInstanceOf(VehicleNotAvailableException.class);
        }

        @Test
        @DisplayName("Doit accepter une réservation back-to-back")
        void should_accept_back_to_back_booking() {
            // Première : J+1 à J+3 10h
            LocalDateTime end1 = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0);
            bookingService.createBooking(new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    LocalDateTime.now().plusDays(1), end1,
                    UUID.randomUUID()
            ));

            // Deuxième commence exactement quand la première finit
            CreateBookingCommand backToBack = new CreateBookingCommand(
                    validVehicleId, validRenterId,
                    end1, end1.plusDays(2),
                    UUID.randomUUID()
            );

            assertThat(bookingService.createBooking(backToBack)).isNotNull();
        }
    }
}