package com.carrental.platform.user.adapter.in.web.dto;

import com.carrental.platform.user.domain.model.KycStatus;
import com.carrental.platform.user.domain.model.UserRole;

import java.util.UUID;

/**
 * DTO sortant pour les réponses HTTP.
 *
 * ⚠️ Aucun champ sensible : pas de password, pas de version, pas d'infos internes.
 */
public record UserResponse(
        UUID id,
        String username,
        String firstname,
        String lastname,
        String email,
        UserRole role,
        KycStatus kycStatus
) {}