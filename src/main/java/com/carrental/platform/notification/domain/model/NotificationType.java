package com.carrental.platform.notification.domain.model;

public enum NotificationType {
    BOOKING_CREATED,                // Nouvelle réservation (n'est plus émis, conservé pour l'historique en base)
    BOOKING_AWAITING_CONFIRMATION,  // Demande à confirmer par le propriétaire
    BOOKING_CONFIRMED,              // Réservation confirmée
    BOOKING_CANCELLED,              // Réservation annulée
    PAYMENT_REQUESTED,              // Lien de paiement à régler
    PAYMENT_AUTHORIZED,             // Empreinte enregistrée (fonds bloqués)
    PAYMENT_RECEIVED,               // Paiement débité
    PAYMENT_RELEASED,               // Empreinte libérée
    PAYMENT_REFUNDED,               // Remboursement effectué
    KYC_VERIFIED,                   // Identité vérifiée
    REVIEW_RECEIVED                 // Nouvel avis reçu
}
