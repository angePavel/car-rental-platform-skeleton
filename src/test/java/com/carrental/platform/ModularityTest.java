package com.carrental.platform;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Test d'architecture : vérifie que les règles Spring Modulith sont respectées.
 *
 * Ce test ÉCHOUE si :
 *   - Un module dépend d'un module non autorisé
 *   - Un module utilise un type non-exposé d'un autre module
 *   - Une dépendance circulaire est détectée
 *
 * C'est un FILET DE SÉCURITÉ pour empêcher les dérives architecturales.
 * Il s'exécute automatiquement à chaque `mvn test` (donc en CI).
 */
class ModularityTest {

    private static final ApplicationModules MODULES =
            ApplicationModules.of(CarRentalPlatformApplication.class);

    @Test
    void should_respect_modular_structure() {
        MODULES.verify();
    }

    @Test
    void should_print_module_canvas() {
        // Affiche la structure pour debug (visible avec mvn test -X)
        System.out.println(MODULES);
    }
}