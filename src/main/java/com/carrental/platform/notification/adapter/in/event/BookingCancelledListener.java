package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class BookingCancelledListener {

    private static final Logger log = LoggerFactory.getLogger(BookingCancelledListener.class);

    private final SendNotificationUseCase sendNotificationUseCase;

    public BookingCancelledListener(SendNotificationUseCase sendNotificationUseCase) {
        this.sendNotificationUseCase = sendNotificationUseCase;
    }

    @ApplicationModuleListener
    public void onBookingCancelled(BookingCancelledEvent event) {
        log.info("❌ BookingCancelledEvent reçu pour bookingId={}", event.bookingId());

        sendNotificationUseCase.send(
                event.renterId(),
                "Votre réservation a été annulée",
                String.format(
                        "Votre réservation (ID: %s) a été annulée. Aucun montant ne sera prélevé.",
                        event.bookingId()
                ),
                NotificationType.BOOKING_CANCELLED,
                NotificationChannel.EMAIL
        );
    }
}