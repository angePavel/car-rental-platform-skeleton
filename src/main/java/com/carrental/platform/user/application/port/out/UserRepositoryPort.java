package com.carrental.platform.user.application.port.out;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.user.domain.model.User;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de sortie : besoin du module user vis-à-vis de la persistance.
 * L'implémentation concrète (JPA, MongoDB, etc.) est fournie par un adapter.
 *
 * ⚠️ Note : ce port parle UNIQUEMENT le langage du domaine (User),
 * jamais celui de la persistance (UserEntity, JpaRepository).
 */
public interface UserRepositoryPort {

    /**
     * Sauvegarde un utilisateur (création ou mise à jour).
     * @return l'utilisateur sauvegardé (avec son ID généré si création)
     */
    User save(User user);

    /**
     * Recherche un utilisateur par son identifiant technique.
     */
    Optional<User> findById(UUID id);

    /**
     * Recherche un utilisateur par son email (unique).
     */
    Optional<User> findByEmail(String email);

    /**
     * Recherche un utilisateur par son username (unique).
     */
    Optional<User> findByUsername(String username);

    /**
     * Vérifie l'existence d'un utilisateur par email.
     * Utile pour valider l'unicité AVANT un insert.
     */
    boolean existsByEmail(String email);

    /**
     * Récupère tous les utilisateurs (démo ; en prod, on paginerait).
     */
    PageResult<User> findAll(PageQuery query);

    /**
     * Supprime un utilisateur par son ID.
     * @return true si supprimé, false s'il n'existait pas
     */
    boolean deleteById(UUID id);
}