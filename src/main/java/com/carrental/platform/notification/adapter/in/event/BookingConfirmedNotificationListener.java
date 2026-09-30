package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class BookingConfirmedNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(BookingConfirmedNotificationListener.class);

    private final SendNotificationUseCase sendNotificationUseCase;

    public BookingConfirmedNotificationListener(SendNotificationUseCase sendNotificationUseCase) {
        this.sendNotificationUseCase = sendNotificationUseCase;
    }

    @ApplicationModuleListener
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        log.info("✅ BookingConfirmedEvent reçu pour bookingId={}", event.bookingId());

        sendNotificationUseCase.send(
                event.renterId(),
                "Votre réservation est confirmée",
                String.format(
                        "Bonne nouvelle ! Votre réservation (ID: %s) a été confirmée par le propriétaire.",
                        event.bookingId()
                ),
                NotificationType.BOOKING_CONFIRMED,
                NotificationChannel.EMAIL
        );
    }
}