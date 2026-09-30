package com.carrental.platform;

import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Classe de base pour tous les tests d'intégration.
 *
 * ⚠️ Pattern "singleton container" : le conteneur PostgreSQL est démarré
 * UNE seule fois pour toute la suite (toutes les classes *IT), dans un bloc static,
 * et arrêté automatiquement par Testcontainers (Ryuk) à la fin de la JVM.
 *
 * Pourquoi pas @Testcontainers + @Container ? L'extension JUnit arrête le conteneur
 * à la fin de CHAQUE classe de test et en redémarre un autre (nouveau port) pour la
 * suivante. Or Spring met en cache son contexte entre les classes : la 2e classe
 * réutiliserait une datasource pointant vers un conteneur arrêté.
 *
 * Chaque classe de test qui étend cette classe aura accès à :
 * - un vrai PostgreSQL avec le schéma migré par Flyway
 * - un contexte Spring complet (partagé entre les classes grâce au cache)
 * - tous les beans injectables
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:15-alpine")   // ⚠️ même version que docker-compose.yml
                    .withDatabaseName("carrental_test")
                    .withUsername("test")
                    .withPassword("test");

    static {
        POSTGRES.start();
    }

    /**
     * Injecte dynamiquement les propriétés de connexion au conteneur
     * dans le contexte Spring. Remplace les propriétés du application.yml.
     */
    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}