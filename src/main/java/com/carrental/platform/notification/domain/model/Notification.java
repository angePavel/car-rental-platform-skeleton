package com.carrental.platform.notification.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public record Notification(
        UUID id,
        UUID recipientId,
        String subject,
        String message,
        NotificationType type,
        NotificationChannel channel,
        boolean read,
        LocalDateTime createdAt,
        LocalDateTime sentAt,
        NotificationDeliveryStatus deliveryStatus
) {
    // La notification est-elle récente (moins de 24h) ?
    public boolean isRecent() {
        return createdAt.isAfter(LocalDateTime.now().minusDays(1));
    }

    // Peut-on la marquer comme lue ?
    public boolean canBeMarkedAsRead() {
        return !this.read;
    }
}