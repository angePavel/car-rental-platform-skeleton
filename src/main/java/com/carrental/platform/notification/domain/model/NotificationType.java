package com.carrental.platform.notification.domain.model;

public enum NotificationType {
    BOOKING_CREATED,      // Nouvelle réservation
    BOOKING_CONFIRMED,    // Réservation confirmée
    BOOKING_CANCELLED,    // Réservation annulée
    PAYMENT_RECEIVED,     // Paiement reçu
    KYC_VERIFIED,         // Identité vérifiée
    REVIEW_RECEIVED       // Nouvel avis reçu
}
