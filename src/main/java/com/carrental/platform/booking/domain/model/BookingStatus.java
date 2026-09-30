package com.carrental.platform.booking.domain.model;

public enum BookingStatus {
    PENDING,     // En attente de confirmation du propriétaire
    CONFIRMED,   // Confirmée
    CANCELLED,   // Annulée
    COMPLETED,   // Terminée
    DISPUTED
}
