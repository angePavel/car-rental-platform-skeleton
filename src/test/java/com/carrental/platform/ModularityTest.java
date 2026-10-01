package com.carrental.platform;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModuleDependencies;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.core.NamedInterface;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'architecture : vérifie que les règles Spring Modulith sont respectées.
 *
 * Ce test ÉCHOUE si :
 *   - Un module dépend d'un module non autorisé
 *   - Un module utilise un type non-exposé d'un autre module
 *   - Une dépendance circulaire est détectée
 *   - Une dépendance autorisée n'est plus utilisée (liste qui dérive)
 *   - Un module autorise l'accès à un AUTRE module entier au lieu d'une named interface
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

    /**
     * verify() contrôle que tout ce qui est UTILISÉ est autorisé, mais pas l'inverse :
     * une dépendance autorisée devenue inutile resterait dans la liste pour toujours,
     * et la liste finirait par ne plus refléter l'architecture réelle.
     */
    @Test
    void should_not_declare_unused_dependencies() {
        List<String> unused = new ArrayList<>();

        for (ApplicationModule module : MODULES) {
            ApplicationModuleDependencies actual = module.getDirectDependencies(MODULES);

            module.getAllowedDependencies(MODULES).stream()
                    .map(ApplicationModule.AllowedDependency::getTargetModule)
                    .distinct()
                    .filter(target -> !actual.contains(target))
                    .forEach(target -> unused.add(name(module) + " → " + name(target)));
        }

        assertThat(unused)
                .as("Dépendances déclarées dans allowedDependencies mais jamais utilisées : "
                        + "retirez-les du package-info.java du module")
                .isEmpty();
    }

    /**
     * "user" ouvre TOUT le module user ; "user::api" n'ouvre que son API publique.
     * On impose la seconde forme, sauf vers les modules OPEN (shared), conçus pour être partagés.
     */
    @Test
    void should_only_allow_named_interfaces_of_other_modules() {
        List<String> wholeModuleAccess = new ArrayList<>();

        for (ApplicationModule module : MODULES) {
            module.getAllowedDependencies(MODULES).stream()
                    .filter(allowed -> !allowed.getTargetModule().isOpen())
                    .filter(allowed -> isWholeModule(allowed.getTargetNamedInterface()))
                    .forEach(allowed -> wholeModuleAccess.add(
                            name(module) + " → " + name(allowed.getTargetModule())));
        }

        assertThat(wholeModuleAccess)
                .as("Dépendances vers un module entier : utilisez \"module::interface\" (ex. \"user::api\")")
                .isEmpty();
    }

    @Test
    void should_print_module_canvas() {
        // Affiche la structure pour debug (visible avec mvn test -X)
        System.out.println(MODULES);
    }

    private static boolean isWholeModule(NamedInterface namedInterface) {
        return namedInterface == null || !namedInterface.isNamed();
    }

    private static String name(ApplicationModule module) {
        return module.getIdentifier().toString();
    }
}
