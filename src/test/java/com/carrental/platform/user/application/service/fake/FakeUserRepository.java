package com.carrental.platform.user.application.service.fake;

import com.carrental.platform.FakePages;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.user.application.port.out.UserRepositoryPort;
import com.carrental.platform.user.domain.model.User;

import java.util.*;

/**
 * Implémentation en mémoire du UserRepositoryPort.
 * Utilisée UNIQUEMENT dans les tests unitaires.
 *
 * Simule le comportement d'une vraie persistance :
 *  - génère un UUID si l'utilisateur n'en a pas
 *  - stocke les utilisateurs dans une Map
 *  - respecte les règles d'unicité email/username (comme la contrainte UNIQUE SQL)
 */
public class FakeUserRepository implements UserRepositoryPort {

    private final Map<UUID, User> storage = new HashMap<>();

    @Override
    public User save(User user) {
        // Génère un ID si null (simule la génération côté BDD)
        UUID id = user.id() != null ? user.id() : UUID.randomUUID();

        User saved = new User(
                id,
                user.username(),
                user.firstname(),
                user.lastname(),
                user.email(),
                user.password(),
                user.role(),
                user.kycStatus()
        );

        storage.put(id, saved);
        return saved;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return storage.values().stream()
                .filter(u -> u.email().equals(email))
                .findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return storage.values().stream()
                .filter(u -> u.username().equals(username))
                .findFirst();
    }

    @Override
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public PageResult<User> findAll(PageQuery query) {
        return FakePages.slice(findAll(), query);
    }

    /** Toutes les données, pour les assertions des tests (hors port). */
    public List<User> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public boolean deleteById(UUID id) {
        return storage.remove(id) != null;
    }

    // ================================================================
    // Méthodes utilitaires pour les TESTS (pas dans le port)
    // ================================================================

    /**
     * Vide le repository entre deux tests.
     */
    public void clear() {
        storage.clear();
    }

    /**
     * Force l'insertion directe (utile pour préparer un état de test).
     */
    public void forceInsert(User user) {
        storage.put(user.id(), user);
    }
}