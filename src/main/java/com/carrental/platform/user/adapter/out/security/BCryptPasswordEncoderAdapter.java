package com.carrental.platform.user.adapter.out.security;

import com.carrental.platform.user.application.port.out.PasswordEncoderPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Adapter de hashage de mot de passe.
 * Implémente PasswordEncoderPort en utilisant BCrypt de Spring Security.
 *
 * ⚠️ C'est LE seul endroit du projet où BCrypt apparaît.
 * Si demain on passe à Argon2, on crée un Argon2PasswordEncoderAdapter
 * et on remplace juste cette classe.
 */
@Component
public class BCryptPasswordEncoderAdapter implements PasswordEncoderPort {

    private final BCryptPasswordEncoder delegate = new BCryptPasswordEncoder();

    @Override
    public String encode(String rawPassword) {
        return delegate.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        return delegate.matches(rawPassword, encodedPassword);
    }
}