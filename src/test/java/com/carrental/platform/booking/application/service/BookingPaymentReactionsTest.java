package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.domain.event.BookingAwaitingConfirmationEvent;
import com.carrental.platform.booking.domain.event.BookingCancellationReason;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La réservation avance au rythme de son paiement (événements de payment),
 * et ses échéances sont tenues.
 */
@DisplayName("BookingLifecycleService - paiement et échéances")
class BookingPaymentReactionsTest {

    private final BookingTestFixture fixture = new BookingTestFixture();
    private final BookingLifecycleService lifecycle = fixture.lifecycle;

    @Nested
    @DisplayName("Empreinte posée")
    class PaymentAuthorized {

        @Test
        @DisplayName("La demande part chez le propriétaire, avec 48 h pour confirmer")
        void should_submit_to_owner() {
            UUID id = fixture.create().booking().id();

            lifecycle.onPaymentAuthorized(id);

            Booking pending = fixture.booking(id);
            assertThat(pending.status()).isEqualTo(BookingStatus.PENDING);
            assertThat(pending.confirmationDeadline())
                    .isEqualTo(fixture.clock.instant().plus(BookingTestFixture.OWNER_WINDOW));

            BookingAwaitingConfirmationEvent event =
                    fixture.events.getLastEventOfType(BookingAwaitingConfirmationEvent.class);
            assertThat(event.ownerId()).isEqualTo(fixture.ownerId);
            assertThat(event.confirmationDeadline()).isEqualTo(pending.confirmationDeadline());
        }

        @Test
        @DisplayName("Événement rejoué : rien ne change, pas de second message au propriétaire")
        void should_ignore_replayed_event() {
            Booking pending = fixture.awaitingOwner();

            lifecycle.onPaymentAuthorized(pending.id());

            assertThat(fixture.events.getPublishedEvents()).isEmpty();
            assertThat(fixture.booking(pending.id()).confirmationDeadline()).isEqualTo(pending.confirmationDeadline());
        }

        @Test
        @DisplayName("Réservation annulée entre-temps : l'empreinte est aussitôt libérée")
        void should_release_payment_of_cancelled_booking() {
            UUID id = fixture.create().booking().id();
            lifecycle.cancelBooking(id);

            lifecycle.onPaymentAuthorized(id);

            assertThat(fixture.booking(id).status()).isEqualTo(BookingStatus.CANCELLED);
            assertThat(fixture.payment.cancellations()).containsExactly(id, id);
        }
    }

    @Nested
    @DisplayName("Paiement non finalisé ou échoué")
    class PaymentNotCompleted {

        @Test
        @DisplayName("Page de paiement expirée : annulée (PAYMENT_NOT_COMPLETED), propriétaire non concerné")
        void should_cancel_when_checkout_expires() {
            UUID id = fixture.create().booking().id();

            lifecycle.onCheckoutExpired(id);

            BookingCancelledEvent event = fixture.events.getLastEventOfType(BookingCancelledEvent.class);
            assertThat(event.reason()).isEqualTo(BookingCancellationReason.PAYMENT_NOT_COMPLETED);
            assertThat(event.wasSubmittedToOwner()).isFalse();
        }

        @Test
        @DisplayName("Empreinte expirée avant confirmation : annulée (PAYMENT_FAILED)")
        void should_cancel_when_authorization_expires() {
            Booking pending = fixture.awaitingOwner();

            lifecycle.onAuthorizationExpired(pending.id());

            assertThat(fixture.events.getLastEventOfType(BookingCancelledEvent.class).reason())
                    .isEqualTo(BookingCancellationReason.PAYMENT_FAILED);
        }
    }

    @Nested
    @DisplayName("Débit constaté (réconciliation)")
    class PaymentCaptured {

        @Test
        @DisplayName("Débité alors que la réservation attend encore : elle est confirmée")
        void should_confirm_pending_booking() {
            Booking pending = fixture.awaitingOwner();

            lifecycle.onPaymentCaptured(pending.id());

            assertThat(fixture.booking(pending.id()).status()).isEqualTo(BookingStatus.CONFIRMED);
            assertThat(fixture.events.hasPublishedEventOfType(BookingConfirmedEvent.class)).isTrue();
        }

        @Test
        @DisplayName("Débité pour une réservation annulée : l'argent est rendu")
        void should_refund_cancelled_booking() {
            Booking pending = fixture.awaitingOwner();
            lifecycle.cancelBooking(pending.id());

            lifecycle.onPaymentCaptured(pending.id());

            assertThat(fixture.payment.refunds()).containsOnlyKeys(pending.id());
        }
    }

    @Nested
    @DisplayName("Échéance du propriétaire")
    class OwnerDeadline {

        @Test
        @DisplayName("48 h sans réponse : annulée (OWNER_DID_NOT_CONFIRM), empreinte libérée")
        void should_expire_unconfirmed_booking() {
            Booking pending = fixture.awaitingOwner();
            fixture.clock.advance(BookingTestFixture.OWNER_WINDOW);

            assertThat(lifecycle.findOverdueBookingIds()).containsExactly(pending.id());
            lifecycle.expireIfOverdue(pending.id());

            assertThat(fixture.booking(pending.id()).status()).isEqualTo(BookingStatus.CANCELLED);
            assertThat(fixture.payment.cancellations()).containsExactly(pending.id());
            assertThat(fixture.events.getLastEventOfType(BookingCancelledEvent.class).reason())
                    .isEqualTo(BookingCancellationReason.OWNER_DID_NOT_CONFIRM);
        }

        @Test
        @DisplayName("Avant l'échéance : rien n'est annulé")
        void should_not_expire_before_deadline() {
            Booking pending = fixture.awaitingOwner();
            fixture.clock.advance(BookingTestFixture.OWNER_WINDOW.minus(Duration.ofMinutes(1)));

            assertThat(lifecycle.findOverdueBookingIds()).isEmpty();
            lifecycle.expireIfOverdue(pending.id());

            assertThat(fixture.booking(pending.id()).status()).isEqualTo(BookingStatus.PENDING);
        }

        @Test
        @DisplayName("Confirmée entre la détection et le traitement : laissée intacte")
        void should_not_expire_booking_confirmed_meanwhile() {
            Booking pending = fixture.awaitingOwner();
            lifecycle.confirmBooking(pending.id());
            fixture.clock.advance(BookingTestFixture.OWNER_WINDOW);

            lifecycle.expireIfOverdue(pending.id());

            assertThat(fixture.booking(pending.id()).status()).isEqualTo(BookingStatus.CONFIRMED);
        }
    }
}
