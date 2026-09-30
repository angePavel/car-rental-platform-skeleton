package com.carrental.platform.user.adapter.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.carrental.platform.user.domain.model.UserRole;

/**
 * DTO entrant pour POST /api/users.
 *
 * ⚠️ Ce DTO est spécifique à l'API HTTP. Il ne doit jamais fuiter
 * dans le domaine ni dans le service.
 */
public record CreateUserRequest(

        @NotBlank(message = "Le username est obligatoire")
        @Size(min = 3, max = 50, message = "Le username doit contenir entre 3 et 50 caractères")
        String username,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100)
        String firstname,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100)
        String lastname,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Format d'email invalide")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
        String password,

        @NotNull(message = "Le rôle est obligatoire")
        UserRole role
) {}