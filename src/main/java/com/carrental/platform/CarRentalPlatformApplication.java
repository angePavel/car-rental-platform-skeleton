package com.carrental.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Point d'entrée de l'application.
 * <p>
 * {@link Modulithic} déclare explicitement le nom système utilisé par Spring Modulith
 * (préfixe des topics Kafka d'externalisation, nommage dans la documentation générée, etc.).
 * Chaque sous-package direct de {@code com.carrental.platform} (user, vehicle, booking,
 * payment, notification, shared) est automatiquement considéré comme un module applicatif.
 */
@SpringBootApplication
@Modulithic(systemName = "car-rental-platform")
@EnableAsync
public class CarRentalPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(CarRentalPlatformApplication.class, args);
    }

}
