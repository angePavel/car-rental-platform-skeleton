package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.domain.event.BookingCancellationReason;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.exception.BookingPaymentFailedException;
import com.carrental.platform.booking.domain.exception.InvalidBookingStateException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("BookingLifecycleService - ConfirmBookingUseCase")
class BookingServiceConfirmTest {

    private final BookingTestFixture fixture = new BookingTestFixture();
    private final BookingLifecycleService lifecycle = fixture.lifecycle;

    @Test
    @DisplayName("Doit confirmer une réservation dont les fonds sont bloqués, et débiter le paiement")
    void should_confirm_and_capture() {
        Booking pending = fixture.awaitingOwner();

        Booking confirmed = lifecycle.confirmBooking(pending.id());

        assertThat(confirmed.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(fixture.payment.captures()).containsExactly(pending.id());
    }

    @Test
    @DisplayName("Doit publier BookingConfirmedEvent")
    void should_publish_confirmed_event() {
        Booking pending = fixture.awaitingOwner();

        lifecycle.confirmBooking(pending.id());

        assertThat(fixture.events.hasPublishedEventOfType(BookingConfirmedEvent.class)).isTrue();
    }

    @Test
    @DisplayName("Débit refusé : la réservation est annulée et l'échec signalé")
    void should_cancel_when_capture_fails() {
        Booking pending = fixture.awaitingOwner();
        fixture.payment.failCaptures();

        assertThatThrownBy(() -> lifecycle.confirmBooking(pending.id()))
                .isInstanceOf(BookingPaymentFailedException.class);

        assertThat(fixture.booking(pending.id()).status()).isEqualTo(BookingStatus.CANCELLED);
        BookingCancelledEvent event = fixture.events.getLastEventOfType(BookingCancelledEvent.class);
        assertThat(event.reason()).isEqualTo(BookingCancellationReason.PAYMENT_FAILED);
        assertThat(event.wasSubmittedToOwner()).isTrue();
    }

    @Test
    @DisplayName("Doit refuser de confirmer tant que le locataire n'a pas payé")
    void should_reject_confirming_unpaid_booking() {
        UUID bookingId = fixture.create().booking().id();

        assertThatThrownBy(() -> lifecycle.confirmBooking(bookingId))
                .isInstanceOf(InvalidBookingStateException.class);
        assertThat(fixture.payment.captures()).isEmpty();
    }

    @Test
    @DisplayName("Doit refuser de confirmer après l'échéance de 48 h")
    void should_reject_confirming_after_deadline() {
        Booking pending = fixture.awaitingOwner();
        fixture.clock.advance(BookingTestFixture.OWNER_WINDOW.plus(Duration.ofMinutes(1)));

        assertThatThrownBy(() -> lifecycle.confirmBooking(pending.id()))
                .isInstanceOf(InvalidBookingStateException.class);
    }

    @Test
    @DisplayName("Doit refuser de confirmer une réservation déjà annulée")
    void should_reject_confirming_cancelled_booking() {
        Booking pending = fixture.awaitingOwner();
        lifecycle.cancelBooking(pending.id());

        var bookingId = pending.id();

        assertThatThrownBy(() -> lifecycle.confirmBooking(bookingId))
                .isInstanceOf(InvalidBookingStateException.class);
    }

    @Test
    @DisplayName("Doit lever BookingNotFoundException pour un ID inconnu")
    void should_throw_for_unknown_booking() {
        var uuid = UUID.randomUUID();
        assertThatThrownBy(() -> lifecycle.confirmBooking(uuid))
                .isInstanceOf(BookingNotFoundException.class);
    }
}
