package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.provider.ProviderEvent;
import com.carrental.platform.payment.application.port.in.provider.ProviderEventReceived;
import com.carrental.platform.payment.application.port.in.provider.ProviderObjectType;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.RefundStatus;
import com.carrental.platform.payment.domain.event.PaymentAuthorizedEvent;
import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.event.PaymentCancelledEvent;
import com.carrental.platform.payment.domain.event.PaymentRefundedEvent;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Traitement des événements du prestataire : doublons, désordre, pertes.
 */
@DisplayName("Événements du prestataire (webhooks)")
class ProviderEventProcessingTest {

    private final PaymentTestFixture fixture = new PaymentTestFixture();

    private Payment payment(UUID reference) {
        return fixture.repository.getByReference(reference);
    }

    private long authorizedEvents() {
        return fixture.events.getPublishedEvents().stream().filter(PaymentAuthorizedEvent.class::isInstance).count();
    }

    @Nested
    @DisplayName("Réception")
    class Reception {

        @Test
        @DisplayName("Un même événement reçu deux fois n'est mis en file qu'une fois")
        void should_deduplicate_events() {
            ProviderEvent event = new ProviderEvent("evt_1", ProviderObjectType.CHECKOUT_SESSION, "cs_1");

            assertThat(fixture.providerEvents.receive(event)).isTrue();
            assertThat(fixture.providerEvents.receive(event)).isFalse();

            assertThat(fixture.events.getPublishedEvents())
                    .singleElement()
                    .isEqualTo(new ProviderEventReceived(ProviderObjectType.CHECKOUT_SESSION, "cs_1"));
        }
    }

    @Nested
    @DisplayName("Synchronisation avec l'état réel")
    class Synchronization {

        @Test
        @DisplayName("Page validée → empreinte constatée → PaymentAuthorizedEvent")
        void should_authorize_on_completed_checkout() {
            UUID reference = fixture.openPayment();
            fixture.customerPays(reference);

            fixture.synchronizer.synchronize(ProviderObjectType.CHECKOUT_SESSION, payment(reference).providerSessionId());

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.AUTHORIZED);
            assertThat(authorizedEvents()).isEqualTo(1);
        }

        @Test
        @DisplayName("Événement 'empreinte' reçu AVANT celui de la page : retrouvé par sa référence")
        void should_find_payment_by_reference_when_payment_event_comes_first() {
            UUID reference = fixture.openPayment();
            String paymentId = fixture.customerPays(reference);

            fixture.synchronizer.synchronize(ProviderObjectType.PAYMENT, paymentId);

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.AUTHORIZED);
            assertThat(payment(reference).providerPaymentId()).isEqualTo(paymentId);
        }

        @Test
        @DisplayName("Les deux événements de l'empreinte (page + paiement) ne produisent qu'un seul PaymentAuthorizedEvent")
        void should_publish_authorization_once() {
            UUID reference = fixture.openPayment();
            String paymentId = fixture.customerPays(reference);

            fixture.synchronizer.synchronize(ProviderObjectType.PAYMENT, paymentId);
            fixture.synchronizer.synchronize(ProviderObjectType.CHECKOUT_SESSION, payment(reference).providerSessionId());
            fixture.synchronizer.synchronize(ProviderObjectType.PAYMENT, paymentId);

            assertThat(authorizedEvents()).isEqualTo(1);
        }

        @Test
        @DisplayName("Événement en retard : l'état local plus avancé n'est jamais écrasé")
        void should_ignore_stale_event() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);
            String sessionId = payment(reference).providerSessionId();

            fixture.synchronizer.synchronize(ProviderObjectType.CHECKOUT_SESSION, sessionId);   // "page validée", reçu très tard

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.CAPTURED);
        }

        @Test
        @DisplayName("Page expirée sans paiement → CANCELLED(CHECKOUT_EXPIRED)")
        void should_cancel_on_expired_checkout() {
            UUID reference = fixture.openPayment();
            fixture.provider.checkoutExpires(payment(reference).providerSessionId());

            fixture.synchronizer.synchronize(ProviderObjectType.CHECKOUT_SESSION, payment(reference).providerSessionId());

            PaymentCancelledEvent event = fixture.events.getLastEventOfType(PaymentCancelledEvent.class);
            assertThat(event.reason()).isEqualTo(PaymentCancellationReason.CHECKOUT_EXPIRED);
            assertThat(event.reason().wasAuthorized()).isFalse();
        }

        @Test
        @DisplayName("Remboursement en attente puis confirmé par webhook → REFUNDED")
        void should_complete_pending_refund() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);
            fixture.provider.nextRefundStatus(RefundStatus.PENDING);
            fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS);
            String refundId = payment(reference).providerRefundId();

            fixture.provider.refundSettles(refundId, RefundStatus.SUCCEEDED);
            fixture.synchronizer.synchronize(ProviderObjectType.REFUND, refundId);

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.REFUNDED);
            assertThat(fixture.events.hasPublishedEventOfType(PaymentRefundedEvent.class)).isTrue();
        }

        @Test
        @DisplayName("Remboursement finalement refusé → REFUND_FAILED, sans événement client")
        void should_flag_failed_refund() {
            UUID reference = fixture.authorizedPayment();
            fixture.lifecycle.capture(reference);
            fixture.provider.nextRefundStatus(RefundStatus.PENDING);
            fixture.lifecycle.refund(reference, PaymentTestFixture.HUNDRED_EUROS);
            String refundId = payment(reference).providerRefundId();

            fixture.provider.refundSettles(refundId, RefundStatus.FAILED);
            fixture.synchronizer.synchronize(ProviderObjectType.REFUND, refundId);

            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.REFUND_FAILED);
            assertThat(fixture.events.hasPublishedEventOfType(PaymentRefundedEvent.class)).isFalse();
        }
    }

    @Nested
    @DisplayName("Réconciliation (webhooks perdus)")
    class Reconciliation {

        @Test
        @DisplayName("Paiement resté en attente : relu chez le prestataire et rattrapé")
        void should_catch_up_lost_webhook() {
            UUID reference = fixture.openPayment();
            fixture.customerPays(reference);   // le webhook ne nous parviendra jamais
            fixture.clock.advance(Duration.ofMinutes(11));

            int checked = fixture.providerEvents.reconcileStalePayments();

            assertThat(checked).isEqualTo(1);
            assertThat(payment(reference).status()).isEqualTo(PaymentStatus.AUTHORIZED);
        }

        @Test
        @DisplayName("Paiement récent : laissé tranquille (son webhook peut encore arriver)")
        void should_not_check_recent_payments() {
            fixture.openPayment();
            fixture.clock.advance(Duration.ofMinutes(5));

            assertThat(fixture.providerEvents.reconcileStalePayments()).isZero();
        }

        @Test
        @DisplayName("Une erreur sur un paiement n'empêche pas de traiter les autres")
        void should_continue_after_failure() {
            UUID broken = fixture.openPayment();
            UUID healthy = fixture.openPayment();
            fixture.customerPays(healthy);
            fixture.repository.save(withUnknownSession(payment(broken)));
            fixture.clock.advance(Duration.ofMinutes(11));

            assertThat(fixture.providerEvents.reconcileStalePayments()).isEqualTo(2);
            assertThat(payment(healthy).status()).isEqualTo(PaymentStatus.AUTHORIZED);
        }

        private Payment withUnknownSession(Payment payment) {
            return new Payment(payment.id(), payment.reference(), payment.payerId(), payment.amount(),
                    payment.status(), null, null, "cs_inconnu", null, null, payment.checkoutUrl(),
                    payment.expiresAt(), payment.createdAt());
        }
    }
}
