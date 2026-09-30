package com.carrental.platform.user.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository technique Spring Data JPA.
 *
 * ⚠️ Ce repository est INTERNE à l'adapter de persistance.
 * Il ne doit JAMAIS être injecté ailleurs que dans UserPersistenceAdapter.
 *
 * Utilisation : par Spring Data pour générer automatiquement l'implémentation.
 */
@Repository
public interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByUsername(String username);

    boolean existsByEmail(String email);
}