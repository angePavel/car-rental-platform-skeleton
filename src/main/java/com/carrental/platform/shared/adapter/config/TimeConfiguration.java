package com.carrental.platform.shared.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Horloge de l'application.
 *
 * ⚠️ Le code métier ne doit jamais appeler LocalDateTime.now() / Instant.now() directement :
 * il demande l'heure à ce Clock. Les tests injectent un Clock fixe et peuvent ainsi
 * vérifier "l'échéance est dépassée" sans attendre 48 heures.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

    @Bean
    Clock clock() {
        // Fuseau du système : les dates de réservation sont des heures locales (LocalDateTime)
        return Clock.systemDefaultZone();
    }
}
