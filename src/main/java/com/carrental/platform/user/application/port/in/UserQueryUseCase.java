package com.carrental.platform.user.application.port.in;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.user.domain.model.User;

import java.util.Optional;
import java.util.UUID;

/**
 * Port d'entrée : cas d'utilisation de LECTURE d'utilisateurs.
 *
 * ⚠️ Ce port est aussi utilisé par d'autres modules (via un adapter inter-modules).
 * Toute méthode ajoutée ici devient un CONTRAT PUBLIC du module user.
 */
public interface UserQueryUseCase {

    /**
     * Récupère un utilisateur par son ID.
     */
    Optional<User> findById(UUID id);

    /**
     * Récupère un utilisateur par son email.
     */
    Optional<User> findByEmail(String email);

    /**
     * Liste tous les utilisateurs (démo).
     */
    PageResult<User> findAll(PageQuery query);

    /**
     * Vérifie qu'un utilisateur est vérifié KYC.
     * Cas d'usage inter-modules typique : le module booking a besoin
     * de cette info avant d'accepter une réservation.
     */
    boolean isUserVerified(UUID userId);
    /**
     * Vérifie qu'un utilisateur peut effectuer une réservation
     * (KYC vérifié + rôle RENTER ou BOTH).
     * Cas d'usage inter-modules utilisé par le module booking.
     */
    boolean canRent(UUID userId);

    /**
     * Vérifie qu'un utilisateur peut proposer un véhicule
     * (KYC vérifié + rôle OWNER ou BOTH).
     * Cas d'usage inter-modules utilisé par le module vehicle.
     */
    boolean canOwn(UUID userId);
}