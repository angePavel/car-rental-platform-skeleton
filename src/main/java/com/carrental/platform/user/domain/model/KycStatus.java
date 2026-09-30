package com.carrental.platform.user.domain.model;

public enum KycStatus {
    PENDING,   // En attente de vérification
    VERIFIED,  // Vérifié (permis + identité)
    REJECTED   // Refusé
}