package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingAwaitingConfirmationEvent;
import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.Clock;

import static com.carrental.platform.notification.adapter.in.event.NotificationFormats.amount;
import static com.carrental.platform.notification.adapter.in.event.NotificationFormats.deadline;

/**
 * Prévient le propriétaire d'une demande à confirmer.
 *
 * ⚠️ Envoyé une fois les fonds du locataire BLOQUÉS, pas à la création de la réservation :
 * le propriétaire n'est plus dérangé par des demandes qui ne seront jamais payées.
 */
@Component
public class BookingAwaitingConfirmationListener {

    private final SendNotificationUseCase sendNotification;
    private final Clock clock;

    public BookingAwaitingConfirmationListener(SendNotificationUseCase sendNotification, Clock clock) {
        this.sendNotification = sendNotification;
        this.clock = clock;
    }

    @ApplicationModuleListener
    public void onBookingAwaitingConfirmation(BookingAwaitingConfirmationEvent event) {
        if (event.ownerId() == null) {
            return;
        }
        sendNotification.send(
                event.ownerId(),
                "Nouvelle demande de réservation à confirmer",
                String.format("Une réservation de votre véhicule du %s au %s (%s) attend votre confirmation "
                                + "avant le %s. Le paiement du locataire est garanti. Sans réponse de votre part, "
                                + "la demande sera annulée automatiquement.",
                        event.startDate(), event.endDate(), amount(event.totalPrice(), "EUR"),
                        deadline(event.confirmationDeadline(), clock)),
                NotificationType.BOOKING_AWAITING_CONFIRMATION,
                NotificationChannel.EMAIL);
    }
}
