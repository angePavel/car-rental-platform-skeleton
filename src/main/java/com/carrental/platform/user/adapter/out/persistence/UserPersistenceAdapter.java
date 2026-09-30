package com.carrental.platform.user.adapter.out.persistence;

import com.carrental.platform.shared.adapter.out.persistence.ConstraintViolations;
import com.carrental.platform.shared.adapter.out.persistence.SpringDataPages;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.user.application.port.out.UserRepositoryPort;
import com.carrental.platform.user.domain.exception.EmailAlreadyUsedException;
import com.carrental.platform.user.domain.exception.UsernameAlreadyUsedException;
import com.carrental.platform.user.domain.model.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Adapter de persistance : implémente le UserRepositoryPort
 * en utilisant Spring Data JPA (UserJpaRepository) + UserPersistenceMapper.
 *
 * ⚠️ Cette classe est le SEUL point d'entrée vers la base de données
 * pour le module user. Le reste du module (service, domaine) ne connaît
 * que le port, jamais cette classe ni les classes JPA.
 */
@Component
public class UserPersistenceAdapter implements UserRepositoryPort {

    /** Tri stable, obligatoire pour une pagination fiable. */
    private static final Sort SORT = Sort.by("username", "id");

    private final UserJpaRepository jpaRepository;
    private final UserPersistenceMapper mapper;

    public UserPersistenceAdapter(UserJpaRepository jpaRepository,
                                  UserPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    /**
     * ⚠️ saveAndFlush (et non save) : on force l'INSERT/UPDATE maintenant, pour que
     * une violation de contrainte éclate ICI et soit traduite en exception métier,
     * au lieu d'éclater plus tard au commit sous forme d'erreur technique (500).
     */
    @Override
    public User save(User user) {
        try {
            UserEntity savedEntity = jpaRepository.saveAndFlush(mapper.toEntity(user));
            return mapper.toDomain(savedEntity);
        } catch (DataIntegrityViolationException e) {
            throw translate(e, user);
        }
    }

    private RuntimeException translate(DataIntegrityViolationException e, User user) {
        if (ConstraintViolations.isViolationOf(e, "users_email_key")) {
            return new EmailAlreadyUsedException(user.email());
        }
        if (ConstraintViolations.isViolationOf(e, "users_username_key")) {
            return new UsernameAlreadyUsedException(user.username());
        }
        return e;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmail(email)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jpaRepository.findByUsername(username)
                .map(mapper::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public PageResult<User> findAll(PageQuery query) {
        return SpringDataPages.toPageResult(
                jpaRepository.findAll(SpringDataPages.toPageable(query, SORT)),
                mapper::toDomain);
    }

    @Override
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) {
            return false;
        }
        jpaRepository.deleteById(id);
        return true;
    }
}