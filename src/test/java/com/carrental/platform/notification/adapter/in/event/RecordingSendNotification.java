package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Faux port IN qui enregistre les notifications au lieu de les persister.
 */
class RecordingSendNotification implements SendNotificationUseCase {

    record Sent(UUID recipientId, String subject, String message, NotificationType type, NotificationChannel channel) {
    }

    final List<Sent> sent = new ArrayList<>();

    @Override
    public UUID send(UUID recipientId, String subject, String message,
                     NotificationType type, NotificationChannel channel) {
        sent.add(new Sent(recipientId, subject, message, type, channel));
        return UUID.randomUUID();
    }

    List<UUID> recipients() {
        return sent.stream().map(Sent::recipientId).toList();
    }
}
