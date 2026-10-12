package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingCancellationReason;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("BookingCancelledListener")
class BookingCancelledListenerTest {

    private final RecordingSendNotification sendNotification = new RecordingSendNotification();
    private final BookingCancelledListener listener = new BookingCancelledListener(sendNotification);

    private final UUID renterId = UUID.randomUUID();
    private final UUID ownerId = UUID.randomUUID();

    private BookingCancelledEvent event(BookingCancellationReason reason, boolean submittedToOwner) {
        return new BookingCancelledEvent(UUID.randomUUID(), UUID.randomUUID(), renterId, ownerId, reason, submittedToOwner);
    }

    @Test
    @DisplayName("Demande soumise au propriétaire : locataire ET propriétaire prévenus")
    void should_notify_renter_and_owner() {
        listener.onBookingCancelled(event(BookingCancellationReason.CANCELLED_BY_USER, true));

        assertThat(sendNotification.recipients()).containsExactly(renterId, ownerId);
        assertThat(sendNotification.sent).allSatisfy(n -> assertThat(n.type()).isEqualTo(NotificationType.BOOKING_CANCELLED));
    }

    @Test
    @DisplayName("Jamais payée : le propriétaire n'en a jamais entendu parler, il n'est pas dérangé")
    void should_not_notify_owner_of_unpaid_request() {
        listener.onBookingCancelled(event(BookingCancellationReason.PAYMENT_NOT_COMPLETED, false));

        assertThat(sendNotification.recipients()).containsExactly(renterId);
        assertThat(sendNotification.sent.getFirst().message()).contains("pas été finalisé");
    }

    @Test
    @DisplayName("Le message explique la raison au propriétaire")
    void should_explain_reason_to_owner() {
        listener.onBookingCancelled(event(BookingCancellationReason.OWNER_DID_NOT_CONFIRM, true));

        assertThat(sendNotification.sent.get(1).message()).contains("pas confirmée dans le délai");
    }
}
