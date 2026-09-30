package com.carrental.platform.user.application.port.in;

import com.carrental.platform.user.domain.model.UserRole;

/**
 * Commande d'entrée pour créer un utilisateur.
 * C'est un DTO applicatif (pas un DTO web, pas une entity).
 */
public record CreateUserCommand(
        String username,
        String firstname,
        String lastname,
        String email,
        String rawPassword,   // ⚠️ mot de passe EN CLAIR (le hashing se fait dans le service)
        UserRole role
) {}