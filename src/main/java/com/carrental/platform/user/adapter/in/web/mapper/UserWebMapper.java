package com.carrental.platform.user.adapter.in.web.mapper;

import com.carrental.platform.user.adapter.in.web.dto.CreateUserRequest;
import com.carrental.platform.user.adapter.in.web.dto.UserResponse;
import com.carrental.platform.user.application.port.in.CreateUserCommand;
import com.carrental.platform.user.domain.model.User;
import org.springframework.stereotype.Component;

/**
 * Mapper de conversion entre les DTOs web et le monde applicatif (commandes/domaine).
 *
 * ⚠️ C'est le SEUL endroit où DTO web et objets applicatifs se rencontrent.
 */
@Component
public class UserWebMapper {

    /**
     * DTO entrant → Commande applicative.
     */
    public CreateUserCommand toCommand(CreateUserRequest request) {
        return new CreateUserCommand(
                request.username(),
                request.firstname(),
                request.lastname(),
                request.email(),
                request.password(),      // ← devient rawPassword côté commande
                request.role()
        );
    }

    /**
     * Domaine → DTO sortant.
     */
    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.id(),
                user.username(),
                user.firstname(),
                user.lastname(),
                user.email(),
                user.role(),
                user.kycStatus()
        );
    }
}