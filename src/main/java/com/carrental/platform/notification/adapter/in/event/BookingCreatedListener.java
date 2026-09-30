package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingCreatedEvent;
import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Adapter d'entrée : écoute les événements BookingCreatedEvent publiés
 * par le module booking.
 * ⚠️ LA MAGIE : ce listener connaît UNIQUEMENT :
 *   - BookingCreatedEvent (l'événement public)
 *   - SendNotificationUseCase (le port IN de son propre module)
 * Il ne connaît NI BookingService, NI BookingEntity, NI le module booking
 * en général. Il réagit juste à un FAIT qui s'est produit.
 */
@Component
public class BookingCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(BookingCreatedListener.class);

    private final SendNotificationUseCase sendNotificationUseCase;

    public BookingCreatedListener(SendNotificationUseCase sendNotificationUseCase) {
        this.sendNotificationUseCase = sendNotificationUseCase;
    }

    /**
     * ⚠️ L'annotation @ApplicationModuleListener est un combo de :
     *   - @Async                    → exécution asynchrone
     *   - @Transactional            → nouvelle transaction
     *   - @TransactionalEventListener(AFTER_COMMIT) → après le commit de l'émetteur
     * Résultat : l'événement n'est traité QUE si le commit a réussi.
     */
    @ApplicationModuleListener
    public void onBookingCreated(BookingCreatedEvent event) {

        log.info("📧 Réception de BookingCreatedEvent pour bookingId={}", event.bookingId());

        // 1. Notifier le LOCATAIRE
        sendNotificationUseCase.send(
                event.renterId(),
                "Votre réservation a été créée",
                String.format(
                        "Votre réservation du %s au %s est en attente de confirmation. " +
                                "Montant total : %s €",
                        event.startDate(), event.endDate(), event.totalPrice()
                ),
                NotificationType.BOOKING_CREATED,
                NotificationChannel.EMAIL
        );

        // 2. Notifier le PROPRIÉTAIRE
        sendNotificationUseCase.send(
                event.vehicleOwnerId(),
                "Nouvelle réservation sur votre véhicule",
                String.format(
                        "Une nouvelle réservation a été effectuée du %s au %s. " +
                                "Vous pouvez la confirmer depuis votre espace.",
                        event.startDate(), event.endDate()
                ),
                NotificationType.BOOKING_CREATED,
                NotificationChannel.EMAIL
        );

        log.info("✅ Notifications envoyées pour bookingId={}", event.bookingId());
    }
}