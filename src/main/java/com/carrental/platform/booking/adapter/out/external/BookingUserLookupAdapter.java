package com.carrental.platform.booking.adapter.out.external;

import com.carrental.platform.booking.application.port.out.UserLookupPort;
import com.carrental.platform.user.application.port.in.UserQueryUseCase;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Adapter inter-modules : implémente UserLookupPort (défini dans booking)
 * en appelant UserQueryUseCase (API publique du module user).
 *
 * ⚠️ SEUL endroit du module booking où on importe du code user.
 * On importe UNIQUEMENT : UserQueryUseCase.
 */
@Component
public class BookingUserLookupAdapter implements UserLookupPort {

    private final UserQueryUseCase userQueryUseCase;

    public BookingUserLookupAdapter(UserQueryUseCase userQueryUseCase) {
        this.userQueryUseCase = userQueryUseCase;
    }

    @Override
    public boolean canRent(UUID userId) {
        return userQueryUseCase.canRent(userId);
    }

    @Override
    public boolean exists(UUID userId) {
        return userQueryUseCase.findById(userId).isPresent();
    }
}