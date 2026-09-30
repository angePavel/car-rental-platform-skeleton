package com.carrental.platform.user.domain.model;

import java.util.UUID;

public record User(
        UUID id,
        String username,
        String firstname,
        String lastname,
        String email,
        String password, // Dans le domaine, on garde le hash
        UserRole role,
        KycStatus kycStatus
) {
    // Méthode métier : un utilisateur peut-il louer un véhicule ?
    public boolean canRent() {
        return this.kycStatus == KycStatus.VERIFIED
                && (this.role == UserRole.RENTER || this.role == UserRole.BOTH);
    }

    // Méthode métier : un utilisateur peut-il proposer un véhicule ?
    public boolean canOwn() {
        return this.kycStatus == KycStatus.VERIFIED
                && (this.role == UserRole.OWNER || this.role == UserRole.BOTH);
    }

    // Méthode métier : l'utilisateur est-il vérifié ?
    public boolean isVerified() {
        return this.kycStatus == KycStatus.VERIFIED;
    }
}