package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingCancellationReason;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Prévient le locataire de l'annulation, avec sa raison ; et le propriétaire si la demande
 * lui avait été soumise.
 *
 * Le sort de l'argent (empreinte libérée, remboursement) est notifié à part, par
 * PaymentNotificationListener, quand payment le confirme.
 */
@Component
public class BookingCancelledListener {

    private static final Logger log = LoggerFactory.getLogger(BookingCancelledListener.class);

    private final SendNotificationUseCase sendNotificationUseCase;

    public BookingCancelledListener(SendNotificationUseCase sendNotificationUseCase) {
        this.sendNotificationUseCase = sendNotificationUseCase;
    }

    @ApplicationModuleListener
    public void onBookingCancelled(BookingCancelledEvent event) {
        log.info("❌ BookingCancelledEvent reçu pour bookingId={} (raison {})", event.bookingId(), event.reason());

        sendNotificationUseCase.send(
                event.renterId(),
                "Votre réservation a été annulée",
                String.format("Votre réservation (ID: %s) a été annulée : %s",
                        event.bookingId(), renterExplanation(event.reason())),
                NotificationType.BOOKING_CANCELLED,
                NotificationChannel.EMAIL
        );

        if (event.wasSubmittedToOwner() && event.ownerId() != null) {
            sendNotificationUseCase.send(
                    event.ownerId(),
                    "Une réservation de votre véhicule a été annulée",
                    String.format("La réservation (ID: %s) a été annulée : %s",
                            event.bookingId(), ownerExplanation(event.reason())),
                    NotificationType.BOOKING_CANCELLED,
                    NotificationChannel.EMAIL
            );
        }
    }

    private static String renterExplanation(BookingCancellationReason reason) {
        return switch (reason) {
            case CANCELLED_BY_USER -> "l'annulation a bien été prise en compte.";
            case PAYMENT_NOT_COMPLETED -> "le paiement n'a pas été finalisé dans le délai imparti. Aucun montant n'a été prélevé.";
            case OWNER_DID_NOT_CONFIRM -> "le propriétaire n'a pas confirmé à temps. Le montant bloqué sur votre carte est libéré.";
            case PAYMENT_FAILED -> "votre paiement n'a pas pu être débité. Aucun montant n'a été prélevé.";
        };
    }

    private static String ownerExplanation(BookingCancellationReason reason) {
        return switch (reason) {
            case CANCELLED_BY_USER -> "elle a été annulée par un utilisateur.";
            case PAYMENT_NOT_COMPLETED, PAYMENT_FAILED -> "le paiement du locataire n'a pas abouti.";
            case OWNER_DID_NOT_CONFIRM -> "vous ne l'avez pas confirmée dans le délai imparti.";
        };
    }
}
