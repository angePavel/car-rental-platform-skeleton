package com.carrental.platform.vehicle.application.port.out;

import java.util.UUID;

/**
 * Port de sortie : besoin du module vehicle vis-à-vis du module user.
 *
 * ⚠️ Ce port est DÉFINI PAR LE MODULE VEHICLE (c'est SON besoin).
 * L'implémentation sera fournie par un adapter qui appellera
 * l'API publique du module user (son Port IN UserQueryUseCase).
 *
 * Règle fondamentale : le module vehicle ne connaît JAMAIS les classes
 * internes du module user (UserEntity, UserJpaRepository, UserService...).
 * Il ne connaît QUE ce contrat qu'il a lui-même défini.
 */
public interface UserLookupPort {

    /**
     * Vérifie qu'un utilisateur existe ET peut posséder un véhicule.
     *
     * Un utilisateur "peut posséder" s'il a un KYC vérifié et
     * un rôle OWNER ou BOTH.
     *
     * @return true si l'utilisateur existe et peut être propriétaire
     */
    boolean canOwnVehicle(UUID userId);

    /**
     * Vérifie que l'utilisateur existe.
     */
    boolean exists(UUID userId);
}