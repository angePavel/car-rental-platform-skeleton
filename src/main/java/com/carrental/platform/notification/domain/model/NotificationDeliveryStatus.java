package com.carrental.platform.notification.domain.model;

public enum NotificationDeliveryStatus {

    /**
     * Notification créée en base mais pas encore traitée par le sender.
     * État initial.
     */
    PENDING,

    /**
     * En cours de traitement par un worker (utile en async / multi-instance).
     * Permet d'éviter qu'un autre worker prenne le même job.
     */
    PROCESSING,

    /**
     * Envoyée avec succès (email/SMS/push accepté par le provider).
     * État terminal.
     */
    SENT,

    /**
     * Échec temporaire (timeout, provider down, rate limit...).
     * Le scheduler repassera cette notification en PENDING pour retry.
     */
    FAILED,

    /**
     * Échec définitif après N tentatives (adresse email invalide, etc.).
     * État terminal. Nécessite une action manuelle ou une alerte.
     */
    DEAD_LETTER,

    /**
     * Notification ignorée volontairement (désabonnement utilisateur,
     * feature flag désactivé...).
     * État terminal.
     */
    SKIPPED
}