package com.carrental.platform.booking.application.port.out;

import java.util.UUID;

/**
 * Port de sortie : besoin du module booking vis-à-vis du module user.
 *
 * ⚠️ Distinct du UserLookupPort de vehicle : c'est LE BESOIN de booking.
 * Si demain on change user, seul l'adapter de booking change.
 */
public interface UserLookupPort {

    /**
     * Vérifie que l'utilisateur peut effectuer une réservation
     * (KYC vérifié + rôle RENTER ou BOTH).
     */
    boolean canRent(UUID userId);

    /**
     * Vérifie que l'utilisateur existe.
     */
    boolean exists(UUID userId);
}