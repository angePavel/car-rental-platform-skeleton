package com.carrental.platform.user.application.port.out;

/**
 * Port de sortie : besoin du module user pour hasher/vérifier des mots de passe.
 *
 * ⚠️ Ce port est défini par le module user, mais peut être partagé avec
 * d'autres modules via le module shared (utile pour l'authentification).
 */
public interface PasswordEncoderPort {

    /**
     * Hache un mot de passe en clair.
     */
    String encode(String rawPassword);

    /**
     * Vérifie qu'un mot de passe en clair correspond à un hash.
     */
    boolean matches(String rawPassword, String encodedPassword);
}