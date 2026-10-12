package com.carrental.platform.payment.domain.model;

import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.exception.IllegalPaymentStateException;
import com.carrental.platform.shared.domain.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Machine à états du paiement : domaine pur, sans Spring ni base.
 */
@DisplayName("Payment - machine à états")
class PaymentTest {

    private static final Money HUNDRED_EUROS = Money.of(new java.math.BigDecimal("100.00"), "EUR");

    private Payment awaiting() {
        return Payment.awaitingAuthorization(UUID.randomUUID(), UUID.randomUUID(), HUNDRED_EUROS,
                "cs_1", URI.create("https://checkout.test/cs_1"), Instant.parse("2030-01-10T09:00:00Z"),
                Instant.parse("2030-01-10T08:00:00Z"));
    }

    @Nested
    @DisplayName("Parcours nominal")
    class HappyPath {

        @Test
        @DisplayName("Attente → empreinte → débit → remboursement")
        void should_follow_full_lifecycle() {
            Payment refunded = awaiting()
                    .authorize("pi_1")
                    .capture()
                    .refundRequested("re_1", HUNDRED_EUROS)
                    .refunded();

            assertThat(refunded.status()).isEqualTo(PaymentStatus.REFUNDED);
            assertThat(refunded.providerPaymentId()).isEqualTo("pi_1");
            assertThat(refunded.providerRefundId()).isEqualTo("re_1");
            assertThat(refunded.refundedAmount()).isEqualTo(HUNDRED_EUROS);
        }

        @Test
        @DisplayName("Annulation : la raison est conservée")
        void should_keep_cancellation_reason() {
            Payment released = awaiting().authorize("pi_1").cancel(PaymentCancellationReason.RELEASED);

            assertThat(released.status()).isEqualTo(PaymentStatus.CANCELLED);
            assertThat(released.cancellationReason()).isEqualTo(PaymentCancellationReason.RELEASED);
        }
    }

    @Nested
    @DisplayName("Robustesse aux webhooks rejoués")
    class Idempotency {

        @Test
        @DisplayName("Refaire une transition déjà faite ne change rien")
        void should_ignore_repeated_transition() {
            Payment authorized = awaiting().authorize("pi_1");

            assertThat(authorized.authorize("pi_1")).isSameAs(authorized);
        }

        @Test
        @DisplayName("Une annulation rejouée garde la raison d'origine")
        void should_keep_first_cancellation_reason() {
            Payment expired = awaiting().cancel(PaymentCancellationReason.CHECKOUT_EXPIRED);

            assertThat(expired.cancel(PaymentCancellationReason.CHECKOUT_CANCELLED).cancellationReason())
                    .isEqualTo(PaymentCancellationReason.CHECKOUT_EXPIRED);
        }
    }

    @Nested
    @DisplayName("Transitions interdites")
    class ForbiddenTransitions {

        @Test
        @DisplayName("Impossible de débiter sans empreinte")
        void should_not_capture_without_authorization() {
            assertThatThrownBy(() -> awaiting().capture())
                    .isInstanceOf(IllegalPaymentStateException.class);
        }

        @Test
        @DisplayName("Impossible d'annuler un paiement débité (il faut le rembourser)")
        void should_not_cancel_captured_payment() {
            Payment captured = awaiting().authorize("pi_1").capture();

            assertThatThrownBy(() -> captured.cancel(PaymentCancellationReason.RELEASED))
                    .isInstanceOf(IllegalPaymentStateException.class);
        }

        @Test
        @DisplayName("Impossible de rembourser plus que le montant payé")
        void should_not_refund_more_than_paid() {
            Payment captured = awaiting().authorize("pi_1").capture();

            assertThatThrownBy(() -> captured.refundRequested("re_1", Money.of(new java.math.BigDecimal("100.01"), "EUR")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Un paiement annulé ne revient jamais en arrière")
        void should_not_leave_terminal_state() {
            Payment cancelled = awaiting().cancel(PaymentCancellationReason.CHECKOUT_EXPIRED);

            assertThat(cancelled.canMoveTo(PaymentStatus.AUTHORIZED)).isFalse();
            assertThatThrownBy(() -> cancelled.authorize("pi_1"))
                    .isInstanceOf(IllegalPaymentStateException.class);
        }
    }
}
