package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.MutableClock;
import com.carrental.platform.notification.domain.model.NotificationType;
import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.event.PaymentCancelledEvent;
import com.carrental.platform.payment.domain.event.PaymentCapturedEvent;
import com.carrental.platform.payment.domain.event.PaymentRefundedEvent;
import com.carrental.platform.payment.domain.event.PaymentRequestedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test unitaire du listener : on appelle directement les méthodes, sans Spring.
 * L'asynchronisme et le déclenchement "après commit" sont couverts par BookingFlowIT.
 */
@DisplayName("PaymentNotificationListener")
class PaymentNotificationListenerTest {

    private static final BigDecimal AMOUNT = new BigDecimal("100.00");

    private final RecordingSendNotification sendNotification = new RecordingSendNotification();
    private final PaymentNotificationListener listener =
            new PaymentNotificationListener(sendNotification, MutableClock.fixed());

    private final UUID payerId = UUID.randomUUID();
    private final UUID reference = UUID.randomUUID();

    @Test
    @DisplayName("Paiement demandé : le payeur reçoit le lien, le montant et l'échéance")
    void should_send_payment_link() {
        listener.onPaymentRequested(new PaymentRequestedEvent(UUID.randomUUID(), reference, payerId, AMOUNT, "EUR",
                URI.create("https://checkout.stripe.test/pay/cs_1"), Instant.parse("2030-01-10T09:00:00Z")));

        assertThat(sendNotification.sent).singleElement().satisfies(n -> {
            assertThat(n.recipientId()).isEqualTo(payerId);
            assertThat(n.type()).isEqualTo(NotificationType.PAYMENT_REQUESTED);
            assertThat(n.message())
                    .contains("https://checkout.stripe.test/pay/cs_1")
                    .contains("100.00 EUR")
                    .contains("10/01/2030 à 10:00");   // échéance affichée à l'heure de Paris
        });
    }

    @Test
    @DisplayName("Paiement débité : PAYMENT_RECEIVED avec le montant")
    void should_notify_capture() {
        listener.onPaymentCaptured(new PaymentCapturedEvent(UUID.randomUUID(), reference, payerId, AMOUNT, "EUR"));

        assertThat(sendNotification.sent).singleElement().satisfies(n -> {
            assertThat(n.type()).isEqualTo(NotificationType.PAYMENT_RECEIVED);
            assertThat(n.message()).contains("100.00 EUR");
        });
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = PaymentCancellationReason.class, names = {"RELEASED", "AUTHORIZATION_EXPIRED"})
    @DisplayName("Empreinte libérée : le payeur est prévenu")
    void should_notify_release(PaymentCancellationReason reason) {
        listener.onPaymentCancelled(new PaymentCancelledEvent(UUID.randomUUID(), reference, payerId, AMOUNT, "EUR", reason));

        assertThat(sendNotification.sent).singleElement()
                .satisfies(n -> assertThat(n.type()).isEqualTo(NotificationType.PAYMENT_RELEASED));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = PaymentCancellationReason.class, names = {"CHECKOUT_EXPIRED", "CHECKOUT_CANCELLED"})
    @DisplayName("Rien n'avait été bloqué : pas de message sur l'argent")
    void should_stay_silent_when_nothing_was_held(PaymentCancellationReason reason) {
        listener.onPaymentCancelled(new PaymentCancelledEvent(UUID.randomUUID(), reference, payerId, AMOUNT, "EUR", reason));

        assertThat(sendNotification.sent).isEmpty();
    }

    @Test
    @DisplayName("Remboursement effectué : montant remboursé")
    void should_notify_refund() {
        listener.onPaymentRefunded(new PaymentRefundedEvent(UUID.randomUUID(), reference, payerId, AMOUNT, "EUR"));

        assertThat(sendNotification.sent).singleElement().satisfies(n -> {
            assertThat(n.type()).isEqualTo(NotificationType.PAYMENT_REFUNDED);
            assertThat(n.message()).contains("100.00 EUR");
        });
    }
}
