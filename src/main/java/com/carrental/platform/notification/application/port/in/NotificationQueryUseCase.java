package com.carrental.platform.notification.application.port.in;

import com.carrental.platform.notification.domain.model.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationQueryUseCase {

    List<Notification> findByRecipientId(UUID recipientId);

    List<Notification> findUnreadByRecipientId(UUID recipientId);

    long countUnread(UUID recipientId);
}