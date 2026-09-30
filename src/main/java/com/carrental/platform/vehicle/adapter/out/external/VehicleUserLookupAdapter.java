package com.carrental.platform.vehicle.adapter.out.external;

import com.carrental.platform.user.application.port.in.UserQueryUseCase;
import com.carrental.platform.user.domain.model.User;
import com.carrental.platform.vehicle.application.port.out.UserLookupPort;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Adapter inter-modules : impl&eacute;mente UserLookupPort (d&eacute;fini dans vehicle)
 * en appelant l'API publique du module user (UserQueryUseCase).
 * &#x26A0;&#xFE0F; C'est LE SEUL endroit du module vehicle o&ugrave; on importe du code du module user.
 * Et on importe UNIQUEMENT :
 *   - UserQueryUseCase (Port IN de user, son API publique)
 *   - User (mod&egrave;le du domaine, expos&eacute;)
 * On n'importe JAMAIS :
 *   - UserService (impl&eacute;mentation)
 *   - UserEntity (technique)
 *   - UserJpaRepository (technique)
 *   - les exceptions internes de user
 */
@Component
public class VehicleUserLookupAdapter implements UserLookupPort {

    private final UserQueryUseCase userQueryUseCase;

    public VehicleUserLookupAdapter(UserQueryUseCase userQueryUseCase) {
        this.userQueryUseCase = userQueryUseCase;
    }

    @Override
    public boolean canOwnVehicle(UUID userId) {
        return userQueryUseCase.findById(userId)
                .map(User::canOwn)     // ← méthode métier du domaine User
                .orElse(false);
    }

    @Override
    public boolean exists(UUID userId) {
        return userQueryUseCase.findById(userId).isPresent();
    }
}