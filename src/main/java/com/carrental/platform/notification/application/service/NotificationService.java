package com.carrental.platform.notification.application.service;

import com.carrental.platform.notification.application.port.in.NotificationQueryUseCase;
import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.application.port.out.NotificationRepositoryPort;
import com.carrental.platform.notification.domain.model.Notification;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationDeliveryStatus;
import com.carrental.platform.notification.domain.model.NotificationType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService implements SendNotificationUseCase, NotificationQueryUseCase {

    private final NotificationRepositoryPort notificationRepository;

    public NotificationService(NotificationRepositoryPort notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // ================================================================
    // SendNotificationUseCase
    // ================================================================

    @Override
    @Transactional
    public UUID send(UUID recipientId,
                     String subject,
                     String message,
                     NotificationType type,
                     NotificationChannel channel) {

        Notification notification = new Notification(
                null,                               // ID généré par la persistance
                recipientId,
                subject,
                message,
                type,
                channel,
                false,                              // non lue par défaut
                LocalDateTime.now(),
                null,                               // sentAt : pas encore envoyée physiquement
                NotificationDeliveryStatus.PENDING
        );

        Notification saved = notificationRepository.save(notification);
        return saved.id();
    }

    // ================================================================
    // NotificationQueryUseCase
    // ================================================================

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByRecipientId(UUID recipientId) {
        return notificationRepository.findByRecipientId(recipientId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findUnreadByRecipientId(UUID recipientId) {
        return notificationRepository.findUnreadByRecipientId(recipientId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(UUID recipientId) {
        return notificationRepository.countUnreadByRecipientId(recipientId);
    }
}