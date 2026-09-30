package com.carrental.platform.vehicle.application.service.fake;

import com.carrental.platform.vehicle.application.port.out.UserLookupPort;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Fake du port inter-modules.
 * Simule le module user sans avoir besoin de le charger.
 */
public class FakeUserLookup implements UserLookupPort {

    private final Set<UUID> validOwners = new HashSet<>();
    private final Set<UUID> existingUsers = new HashSet<>();

    @Override
    public boolean canOwnVehicle(UUID userId) {
        return validOwners.contains(userId);
    }

    @Override
    public boolean exists(UUID userId) {
        return existingUsers.contains(userId);
    }

    // Utilitaires de test
    public void registerValidOwner(UUID userId) {
        validOwners.add(userId);
        existingUsers.add(userId);
    }

    public void registerExistingUser(UUID userId) {
        existingUsers.add(userId);
    }

    public void clear() {
        validOwners.clear();
        existingUsers.clear();
    }
}