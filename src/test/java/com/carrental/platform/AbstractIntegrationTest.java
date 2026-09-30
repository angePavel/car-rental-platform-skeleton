package com.carrental.platform;

import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Classe de base pour tous les tests d'intégration.
 * ⚠️ Le conteneur PostgreSQL est STATIC : il est démarré UNE seule fois
 * pour toute la suite de tests, puis réutilisé (gain de temps considérable).
 * Chaque classe de test qui étend cette classe aura accès à :
 * - un vrai PostgreSQL avec le schéma migré par Flyway
 * - un contexte Spring complet
 * - tous les beans injectables
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)@Testcontainers
@AutoConfigureTestRestTemplate
public abstract class AbstractIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("carrental_test")
                    .withUsername("test")
                    .withPassword("test")
                    .withReuse(true);   // ← réutilise le conteneur entre les runs (dev local)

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