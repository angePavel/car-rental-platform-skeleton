package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.domain.event.BookingCancellationReason;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.exception.InvalidBookingStateException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("BookingLifecycleService - CancelBookingUseCase")
class BookingServiceCancelTest {

    private final BookingTestFixture fixture = new BookingTestFixture();
    private final BookingLifecycleService bookingService = fixture.lifecycle;

    @Test
    @DisplayName("En attente de paiement : annulée, page de paiement fermée")
    void should_cancel_booking_awaiting_payment() {
        UUID id = fixture.create().booking().id();

        Booking cancelled = bookingService.cancelBooking(id);

        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(fixture.payment.cancellations()).containsExactly(id);
        assertThat(fixture.payment.refunds()).isEmpty();
    }

    @Test
    @DisplayName("Fonds bloqués : annulée, empreinte libérée, propriétaire prévenu")
    void should_cancel_booking_awaiting_owner() {
        Booking pending = fixture.awaitingOwner();

        bookingService.cancelBooking(pending.id());

        assertThat(fixture.payment.cancellations()).containsExactly(pending.id());
        BookingCancelledEvent event = fixture.events.getLastEventOfType(BookingCancelledEvent.class);
        assertThat(event.reason()).isEqualTo(BookingCancellationReason.CANCELLED_BY_USER);
        assertThat(event.wasSubmittedToOwner()).isTrue();
        assertThat(event.ownerId()).isEqualTo(fixture.ownerId);
    }

    @Test
    @DisplayName("Déjà débitée : annulée et remboursée intégralement")
    void should_refund_confirmed_booking() {
        Booking confirmed = fixture.confirmed();

        bookingService.cancelBooking(confirmed.id());

        assertThat(fixture.payment.refunds()).containsOnlyKeys(confirmed.id());
        assertThat(fixture.payment.refunds().get(confirmed.id())).isEqualByComparingTo("100.00");
        assertThat(fixture.payment.cancellations()).isEmpty();
    }

    @Test
    @DisplayName("Doit publier BookingCancelledEvent")
    void should_publish_cancelled_event() {
        UUID id = fixture.create().booking().id();
        fixture.events.clear();   // on efface l'event de création

        bookingService.cancelBooking(id);

        assertThat(fixture.events.hasPublishedEventOfType(BookingCancelledEvent.class)).isTrue();
    }

    @Test
    @DisplayName("Doit refuser d'annuler une réservation déjà commencée")
    void should_reject_cancelling_started_booking() {
        Booking confirmed = fixture.confirmed();
        fixture.clock.advance(Duration.ofDays(6));   // la location a commencé

        assertThatThrownBy(() -> bookingService.cancelBooking(confirmed.id()))
                .isInstanceOf(InvalidBookingStateException.class);
    }

    @Test
    @DisplayName("Doit lever BookingNotFoundException pour un ID inconnu")
    void should_throw_for_unknown_booking() {
        UUID bookingId = UUID.randomUUID();
        assertThatThrownBy(() -> bookingService.cancelBooking(bookingId))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    @DisplayName("Doit refuser d'annuler une réservation déjà annulée")
    void should_reject_cancelling_cancelled_booking() {
        UUID id = fixture.create().booking().id();
        bookingService.cancelBooking(id);

        var bookingId = id;

        assertThatThrownBy(() -> bookingService.cancelBooking(bookingId))
                .isInstanceOf(InvalidBookingStateException.class);
    }
}
