package com.carrental.platform.notification.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class NotificationNotFoundException extends DomainException {

    private final UUID notificationId;

    public NotificationNotFoundException(UUID notificationId) {
        super("Aucune notification trouvée avec l'ID : " + notificationId);
        this.notificationId = notificationId;
    }

    public UUID getNotificationId() {
        return notificationId;
    }
}