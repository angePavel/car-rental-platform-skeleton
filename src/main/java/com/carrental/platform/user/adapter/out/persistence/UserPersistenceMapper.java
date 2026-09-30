package com.carrental.platform.user.adapter.out.persistence;

import com.carrental.platform.user.domain.model.User;
import org.springframework.stereotype.Component;

/**
 * Mapper de conversion entre le modèle métier (User) et l'entité JPA (UserEntity).
 *
 * Règle d'or : ce mapper est un ADAPTER. Il est le SEUL endroit où les deux
 * mondes se rencontrent. Ni User ne connaît UserEntity, ni UserEntity ne
 * connaît User.
 */
@Component
public class UserPersistenceMapper {

    /**
     * Domaine → Entité JPA (avant un save/update).
     */
    public UserEntity toEntity(User user) {
        if (user == null) {
            return null;
        }
        return UserEntity.builder()
                .id(user.id())
                .username(user.username())
                .firstname(user.firstname())
                .lastname(user.lastname())
                .email(user.email())
                .password(user.password())
                .role(user.role())
                .kycStatus(user.kycStatus())
                // ⚠️ On NE met PAS version : Hibernate le gère seul
                .build();
    }

    /**
     * Entité JPA → Domaine (après un find/save).
     */
    public User toDomain(UserEntity entity) {
        if (entity == null) {
            return null;
        }
        return new User(
                entity.getId(),
                entity.getUsername(),
                entity.getFirstname(),
                entity.getLastname(),
                entity.getEmail(),
                entity.getPassword(),
                entity.getRole(),
                entity.getKycStatus()
        );
    }
}