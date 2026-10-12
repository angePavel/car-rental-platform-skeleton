package com.carrental.platform.booking.domain.model;

public enum BookingStatus {
    AWAITING_PAYMENT, // Créneau tenu, en attente du paiement (empreinte) du locataire
    PENDING,          // Fonds bloqués, en attente de confirmation du propriétaire
    CONFIRMED,        // Confirmée et débitée
    CANCELLED,        // Annulée
    COMPLETED,        // Terminée
    DISPUTED
}
