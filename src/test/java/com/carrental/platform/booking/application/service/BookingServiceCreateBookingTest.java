package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.port.in.CreatedBooking;
import com.carrental.platform.booking.application.port.out.BookingPaymentPort.PaymentRequest;
import com.carrental.platform.booking.domain.event.BookingCreatedEvent;
import com.carrental.platform.booking.domain.exception.*;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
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

    private final BookingTestFixture fixture = new BookingTestFixture();
    private final BookingService bookingService = fixture.bookingService;

    @Nested
    @DisplayName("Création réussie")
    class SuccessfulCreation {

        @Test
        @DisplayName("Doit créer une réservation en attente de paiement, avec prix calculé")
        void should_create_booking_awaiting_payment() {
            Booking created = fixture.create().booking();

            assertThat(created.id()).isNotNull();
            assertThat(created.status()).isEqualTo(BookingStatus.AWAITING_PAYMENT);
            assertThat(created.totalPrice()).isEqualByComparingTo(new BigDecimal("100.00")); // 50 × 2 jours
        }

        @Test
        @DisplayName("Doit calculer correctement le prix pour 3 jours")
        void should_compute_price_for_3_days() {
            LocalDateTime start = fixture.now().plusDays(1);
            CreateBookingCommand command = new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId, start, start.plusDays(3), UUID.randomUUID());

            assertThat(bookingService.createBooking(command).booking().totalPrice())
                    .isEqualByComparingTo(new BigDecimal("150.00"));
        }

        @Test
        @DisplayName("Doit ouvrir le paiement du montant total, à régler dans l'heure")
        void should_request_payment_with_deadline() {
            CreatedBooking created = fixture.create();

            PaymentRequest request = fixture.payment.requests().getFirst();
            assertThat(request.bookingId()).isEqualTo(created.booking().id());
            assertThat(request.renterId()).isEqualTo(fixture.renterId);
            assertThat(request.amount()).isEqualByComparingTo("100.00");
            assertThat(request.deadline()).isEqualTo(fixture.clock.instant().plus(BookingTestFixture.PAYMENT_WINDOW));

            assertThat(created.paymentUrl()).isNotNull();
            assertThat(created.paymentDeadline()).isEqualTo(request.deadline());
            assertThat(created.booking().paymentDeadline()).isEqualTo(request.deadline());
        }
    }

    @Nested
    @DisplayName("Publication d'événement")
    class EventPublication {

        @Test
        @DisplayName("Doit publier BookingCreatedEvent avec les bons champs")
        void should_publish_booking_created_event() {
            Booking created = fixture.create().booking();

            BookingCreatedEvent event = fixture.events.getLastEventOfType(BookingCreatedEvent.class);
            assertThat(event.bookingId()).isEqualTo(created.id());
            assertThat(event.vehicleId()).isEqualTo(fixture.vehicleId);
            assertThat(event.renterId()).isEqualTo(fixture.renterId);
            assertThat(event.vehicleOwnerId()).isEqualTo(fixture.ownerId);
            assertThat(event.totalPrice()).isEqualByComparingTo(created.totalPrice());
        }
    }

    @Nested
    @DisplayName("Idempotence")
    class Idempotency {

        @Test
        @DisplayName("Doit retourner la même réservation et le même lien de paiement pour un clientRequestId identique")
        void should_return_same_booking_for_duplicate_request() {
            CreateBookingCommand command = fixture.command();

            CreatedBooking first = bookingService.createBooking(command);
            CreatedBooking second = bookingService.createBooking(command);

            assertThat(second.booking().id()).isEqualTo(first.booking().id());
            assertThat(second.paymentUrl()).isEqualTo(first.paymentUrl());
            assertThat(fixture.repository.findAll()).hasSize(1);
        }

        @Test
        @DisplayName("Requête rejouée après paiement : plus de lien de paiement")
        void should_not_return_payment_link_once_paid() {
            CreateBookingCommand command = fixture.command();
            UUID id = bookingService.createBooking(command).booking().id();
            fixture.lifecycle.onPaymentAuthorized(id);

            assertThat(bookingService.createBooking(command).paymentUrl()).isNull();
        }

        @Test
        @DisplayName("Doit rejeter un clientRequestId réutilisé pour d'autres dates")
        void should_reject_reused_client_request_id_with_different_payload() {
            CreateBookingCommand first = fixture.command();
            bookingService.createBooking(first);

            CreateBookingCommand other = new CreateBookingCommand(
                    first.vehicleId(), first.renterId(),
                    first.startDate().plusDays(7), first.endDate().plusDays(7),
                    first.clientRequestId()   // ← même clé, autre demande
            );

            assertThatThrownBy(() -> bookingService.createBooking(other))
                    .isInstanceOf(IdempotencyKeyReusedException.class);
            assertThat(fixture.repository.findAll()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Validation des dates")
    class DateValidation {

        @Test
        @DisplayName("Doit rejeter si fin <= début")
        void should_reject_if_end_before_start() {
            LocalDateTime start = fixture.now().plusDays(2);
            CreateBookingCommand command = new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId, start, start.minusHours(1), UUID.randomUUID());

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(InvalidBookingDatesException.class);
        }

        @Test
        @DisplayName("Doit rejeter si la date de début est dans le passé")
        void should_reject_if_start_in_past() {
            CreateBookingCommand command = new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId,
                    fixture.now().minusHours(1), fixture.now().plusDays(2), UUID.randomUUID());

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(InvalidBookingDatesException.class);
            assertThat(fixture.payment.requests()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Locataire invalide")
    class InvalidRenter {

        @Test
        @DisplayName("Doit lever RenterCannotRentException")
        void should_throw_when_renter_cannot_rent() {
            LocalDateTime start = fixture.now().plusDays(1);
            CreateBookingCommand command = new CreateBookingCommand(
                    fixture.vehicleId, UUID.randomUUID(), start, start.plusDays(2), UUID.randomUUID());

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
            fixture.vehicleLookup.registerUnavailableVehicle(unavailableVehicle, new BigDecimal("50.00"), UUID.randomUUID());
            LocalDateTime start = fixture.now().plusDays(1);
            CreateBookingCommand command = new CreateBookingCommand(
                    unavailableVehicle, fixture.renterId, start, start.plusDays(2), UUID.randomUUID());

            assertThatThrownBy(() -> bookingService.createBooking(command))
                    .isInstanceOf(VehicleNotAvailableException.class);
        }
    }

    @Nested
    @DisplayName("Chevauchement")
    class Overlap {

        @Test
        @DisplayName("Doit rejeter une réservation qui chevauche une réservation en attente de paiement")
        void should_reject_overlapping_booking() {
            LocalDateTime start = fixture.now().plusDays(1);
            bookingService.createBooking(new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId, start, start.plusDays(2), UUID.randomUUID()));

            CreateBookingCommand overlapping = new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId, start.plusDays(1), start.plusDays(3), UUID.randomUUID());

            assertThatThrownBy(() -> bookingService.createBooking(overlapping))
                    .isInstanceOf(VehicleNotAvailableException.class);
        }

        @Test
        @DisplayName("Doit accepter une réservation back-to-back")
        void should_accept_back_to_back_booking() {
            LocalDateTime start = fixture.now().plusDays(1);
            LocalDateTime end = start.plusDays(2);
            bookingService.createBooking(new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId, start, end, UUID.randomUUID()));

            CreateBookingCommand backToBack = new CreateBookingCommand(
                    fixture.vehicleId, fixture.renterId, end, end.plusDays(2), UUID.randomUUID());

            assertThat(bookingService.createBooking(backToBack).booking()).isNotNull();
        }
    }
}
