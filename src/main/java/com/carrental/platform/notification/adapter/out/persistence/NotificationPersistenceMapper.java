package com.carrental.platform.notification.adapter.out.persistence;

import com.carrental.platform.notification.domain.model.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationPersistenceMapper {

    public NotificationEntity toEntity(Notification notification) {
        if (notification == null) return null;

        return NotificationEntity.builder()
                .id(notification.id())
                .recipientId(notification.recipientId())
                .subject(notification.subject())
                .message(notification.message())
                .type(notification.type())
                .channel(notification.channel())
                .read(notification.read())
                .createdAt(notification.createdAt())
                .sentAt(notification.sentAt())
                .deliveryStatus(notification.deliveryStatus())
                .build();
    }

    public Notification toDomain(NotificationEntity entity) {
        if (entity == null) return null;

        return new Notification(
                entity.getId(),
                entity.getRecipientId(),
                entity.getSubject(),
                entity.getMessage(),
                entity.getType(),
                entity.getChannel(),
                entity.isRead(),
                entity.getCreatedAt(),
                entity.getSentAt(),
                entity.getDeliveryStatus()
        );
    }
}