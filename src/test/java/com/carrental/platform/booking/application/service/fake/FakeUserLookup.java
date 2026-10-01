package com.carrental.platform.booking.application.service.fake;

import com.carrental.platform.booking.application.port.out.UserLookupPort;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class FakeUserLookup implements UserLookupPort {

    private final Set<UUID> renters = new HashSet<>();

    @Override
    public boolean canRent(UUID userId) {
        return renters.contains(userId);
    }

    public void registerRenter(UUID userId) {
        renters.add(userId);
    }

    public void clear() {
        renters.clear();
    }
}