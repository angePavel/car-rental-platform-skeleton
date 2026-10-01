package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import com.carrental.platform.payment.domain.event.PaymentSucceededEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test unitaire du listener : on appelle directement la méthode, sans Spring.
 * L'asynchronisme et le déclenchement "après commit" sont couverts par BookingFlowIT.
 */
@DisplayName("PaymentSucceededListener")
class PaymentSucceededListenerTest {

    private final RecordingSendNotification sendNotification = new RecordingSendNotification();
    private final PaymentSucceededListener listener = new PaymentSucceededListener(sendNotification);

    @Test
    @DisplayName("Notifie le payeur avec le montant et la référence de transaction")
    void should_notify_payer_with_amount_and_transaction() {
        UUID payerId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();

        listener.onPaymentSucceeded(new PaymentSucceededEvent(
                UUID.randomUUID(), bookingId, payerId, new BigDecimal("100.00"), "EUR", "TXN-ABC12345"));

        assertThat(sendNotification.sent).singleElement().satisfies(n -> {
            assertThat(n.recipientId()).isEqualTo(payerId);
            assertThat(n.type()).isEqualTo(NotificationType.PAYMENT_RECEIVED);
            assertThat(n.channel()).isEqualTo(NotificationChannel.EMAIL);
            assertThat(n.message())
                    .contains("100.00 EUR")
                    .contains(bookingId.toString())
                    .contains("TXN-ABC12345");
        });
    }

    /**
     * Faux port IN qui enregistre les notifications au lieu de les persister.
     */
    private static final class RecordingSendNotification implements SendNotificationUseCase {

        private final List<SentNotification> sent = new ArrayList<>();

        @Override
        public UUID send(UUID recipientId, String subject, String message,
                         NotificationType type, NotificationChannel channel) {
            sent.add(new SentNotification(recipientId, subject, message, type, channel));
            return UUID.randomUUID();
        }
    }

    private record SentNotification(UUID recipientId, String subject, String message,
                                    NotificationType type, NotificationChannel channel) {
    }
}
