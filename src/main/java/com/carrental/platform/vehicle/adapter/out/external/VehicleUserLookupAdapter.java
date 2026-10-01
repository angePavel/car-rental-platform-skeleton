package com.carrental.platform.vehicle.adapter.out.external;

import com.carrental.platform.user.application.port.in.UserQueryUseCase;
import com.carrental.platform.vehicle.application.port.out.UserLookupPort;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Adapter inter-modules : implémente UserLookupPort (défini dans vehicle)
 * en appelant l'API publique du module user (UserQueryUseCase).
 *
 * ⚠️ C'est LE SEUL endroit du module vehicle où on importe du code du module user,
 * et uniquement UserQueryUseCase. Jamais User (modèle interne de user, qui contient
 * le hash du mot de passe), ni UserService, UserEntity, UserJpaRepository…
 * La règle métier "peut posséder un véhicule" reste dans le module user.
 */
@Component
public class VehicleUserLookupAdapter implements UserLookupPort {

    private final UserQueryUseCase userQueryUseCase;

    public VehicleUserLookupAdapter(UserQueryUseCase userQueryUseCase) {
        this.userQueryUseCase = userQueryUseCase;
    }

    @Override
    public boolean canOwnVehicle(UUID userId) {
        return userQueryUseCase.canOwn(userId);
    }
}
