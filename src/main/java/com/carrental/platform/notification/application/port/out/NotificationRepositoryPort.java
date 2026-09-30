package com.carrental.platform.notification.application.port.out;

import com.carrental.platform.notification.domain.model.Notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepositoryPort {

    Notification save(Notification notification);

    Optional<Notification> findById(UUID id);

    List<Notification> findByRecipientId(UUID recipientId);

    List<Notification> findUnreadByRecipientId(UUID recipientId);

    long countUnreadByRecipientId(UUID recipientId);

    boolean deleteById(UUID id);
}