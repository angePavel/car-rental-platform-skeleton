package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.CaptureOutcome;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.CheckoutStatus;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.ProviderPaymentStatus;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.RefundStatus;
import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.event.PaymentCancelledEvent;
import com.carrental.platform.payment.domain.event.PaymentCapturedEvent;
import com.carrental.platform.payment.domain.event.PaymentRefundedEvent;
import com.carrental.platform.payment.domain.exception.IllegalPaymentStateException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PaymentLifecycleService - débit, annulation, remboursement")
class PaymentLifecycleServiceTest {

    private final PaymentTestFixture fixture = new PaymentTestFixture();

    private Payment payment(UUID reference) {
        return fixture.repository.getByReference(reference);
    }

    @Nested
    @DisplayName("Débit")
    class Capture {

        @Test
        @DisplayName("Débite l'empreinte et publie PaymentCapturedEvent")
        void should_capture_authorized_payment() {
            UUID reference = fixture.authorizedPayment();

            CaptureOutcome outcome = fixture.lifecycle.capture(reference);

            assertThat(outcome).isEqualTo(CaptureOutcome.CAPTURED);
            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.CAPTURED);
            assertThat(fixture.events.hasPublishedEventOfType(PaymentCapturedEvent.class)).isTrue();
        }

        @Test
        @DisplayName("Empreinte expirée à la banque : échec, et le paiement reflète l'état réel")
        void should_fail_when_authorization_expired() {
            UUID reference = fixture.authorizedPayment();
            fixture.provider.expireAuthorization(payment(reference).providerPaymentId());

            CaptureOutcome outcome = fixture.lifecycle.capture(reference);

            assertThat(outcome).isEqualTo(CaptureOutcome.FAILED);
            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.CANCELLED);
            assertThat(payment(reference).cancellationReason()).isEqualTo(PaymentCancellationReason.AUTHORIZATION_EXPIRED);
        }

        @Test
        @DisplayName("Sans empreinte (client n'a pas payé) : échec, sans appel au prestataire")
        void should_fail_without_authorization() {
            UUID reference = fixture.openPayment();

            assertThat(fixture.lifecycle.capture(reference)).isEqualTo(CaptureOutcome.FAILED);
            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.AWAITING_AUTHORIZATION);
        }

        @Test
        @DisplayName("Idempotent : un second débit renvoie CAPTURED sans republier d'événement")
        void should_be_idempotent() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);
            fixture.events.clear();

            assertThat(fixture.lifecycle.capture(reference)).isEqualTo(CaptureOutcome.CAPTURED);
            assertThat(fixture.events.getPublishedEvents()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Annulation")
    class Cancel {

        @Test
        @DisplayName("Client pas encore payé : la page est fermée")
        void should_close_open_checkout() {
            UUID reference = fixture.openPayment();

            fixture.lifecycle.cancel(reference);

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.CANCELLED);
            assertThat(payment(reference).cancellationReason()).isEqualTo(PaymentCancellationReason.CHECKOUT_CANCELLED);
            assertThat(fixture.provider.checkoutStatus(payment(reference).providerSessionId()))
                    .isEqualTo(CheckoutStatus.EXPIRED);
        }

        @Test
        @DisplayName("Client qui paie au même moment : l'empreinte tout juste posée est libérée")
        void should_release_authorization_when_customer_paid_meanwhile() {
            UUID reference = fixture.openPayment();
            String paymentId = fixture.customerPays(reference);   // l'application ne l'a pas encore vu

            fixture.lifecycle.cancel(reference);

            assertThat(fixture.provider.paymentStatus(paymentId)).isEqualTo(ProviderPaymentStatus.CANCELLED);
            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.CANCELLED);
            assertThat(payment(reference).cancellationReason()).isEqualTo(PaymentCancellationReason.RELEASED);
        }

        @Test
        @DisplayName("Empreinte posée : elle est libérée et PaymentCancelledEvent(RELEASED) est publié")
        void should_release_authorization() {
            UUID reference = fixture.authorizedPayment();

            fixture.lifecycle.cancel(reference);

            PaymentCancelledEvent event = fixture.events.getLastEventOfType(PaymentCancelledEvent.class);
            assertThat(event.reason()).isEqualTo(PaymentCancellationReason.RELEASED);
            assertThat(event.reason().wasAuthorized()).isTrue();
        }

        @Test
        @DisplayName("Paiement débité : refus (il faut rembourser)")
        void should_refuse_to_cancel_captured_payment() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);

            assertThatThrownBy(() -> fixture.lifecycle.cancel(reference))
                    .isInstanceOf(IllegalPaymentStateException.class);
        }

        @Test
        @DisplayName("Référence sans paiement : rien à faire")
        void should_ignore_unknown_reference() {
            fixture.lifecycle.cancel(UUID.randomUUID());

            assertThat(fixture.events.getPublishedEvents()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Remboursement")
    class Refund {

        @Test
        @DisplayName("Remboursement confirmé : REFUNDED et PaymentRefundedEvent")
        void should_refund_captured_payment() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);

            fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS);

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.REFUNDED);
            assertThat(fixture.events.getLastEventOfType(PaymentRefundedEvent.class).amount())
                    .isEqualByComparingTo("100.00");
        }

        @Test
        @DisplayName("Remboursement en attente chez le prestataire : REFUND_PENDING, pas encore d'événement")
        void should_wait_for_pending_refund() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);
            fixture.provider.nextRefundStatus(RefundStatus.PENDING);

            fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS);

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.REFUND_PENDING);
            assertThat(fixture.events.hasPublishedEventOfType(PaymentRefundedEvent.class)).isFalse();
        }

        @Test
        @DisplayName("Jamais deux remboursements : la seconde demande est ignorée")
        void should_never_refund_twice() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);

            fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS);
            fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS);

            assertThat(fixture.provider.refundCountFor(payment(reference).providerPaymentId())).isEqualTo(1);
        }

        @Test
        @DisplayName("Paiement non débité : refus")
        void should_refuse_refund_of_uncaptured_payment() {
            UUID reference = fixture.authorizedPayment();

            assertThatThrownBy(() -> fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS))
                    .isInstanceOf(IllegalPaymentStateException.class);
        }
    }
}
