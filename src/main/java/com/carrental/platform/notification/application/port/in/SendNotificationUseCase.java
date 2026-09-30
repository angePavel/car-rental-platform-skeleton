package com.carrental.platform.notification.application.port.in;

import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;

import java.util.UUID;

/**
 * Cas d'utilisation : envoyer une notification.
 *
 * ⚠️ C'est l'API PUBLIQUE du module notification. C'est ce que
 * les autres modules (ou le listener) appellent.
 */
public interface SendNotificationUseCase {

    /**
     * Crée et persiste une notification.
     *
     * @return l'ID de la notification créée
     */
    UUID send(UUID recipientId,
              String subject,
              String message,
              NotificationType type,
              NotificationChannel channel);
}