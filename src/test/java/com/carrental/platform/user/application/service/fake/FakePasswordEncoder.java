package com.carrental.platform.user.application.service.fake;

import com.carrental.platform.user.application.port.out.PasswordEncoderPort;

/**
 * Implémentation déterministe du PasswordEncoderPort pour les tests.
 * Au lieu de BCrypt (lent et aléatoire), on utilise un préfixe prévisible.
 *
 * C'est indispensable : les tests doivent être DÉTERMINISTES.
 * BCrypt produit un hash différent à chaque appel (à cause du salt),
 * ce qui rend les assertions impossibles à écrire.
 */
public class FakePasswordEncoder implements PasswordEncoderPort {

    private static final String PREFIX = "ENCODED[";

    @Override
    public String encode(String rawPassword) {
        return PREFIX + rawPassword + "]";
    }

    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        return encode(rawPassword).equals(encodedPassword);
    }
}