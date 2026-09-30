package com.carrental.platform.user;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.user.adapter.in.web.dto.CreateUserRequest;
import com.carrental.platform.user.adapter.in.web.dto.UserResponse;
import com.carrental.platform.user.domain.model.KycStatus;
import com.carrental.platform.user.domain.model.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserController - Integration Test")
class UserControllerIT extends AbstractIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("POST /api/users → 201 Created + persistance en base")
    void should_create_user_end_to_end() {
        // Given
        CreateUserRequest request = new CreateUserRequest(
                "integration_user",
                "Integration",
                "Test",
                "integration@test.fr",
                "secret123",
                UserRole.RENTER
        );

        // When
        ResponseEntity<UserResponse> response = restTemplate.postForEntity(
                "/api/users", request, UserResponse.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isNotNull();
        assertThat(response.getBody().username()).isEqualTo("integration_user");
        assertThat(response.getBody().kycStatus()).isEqualTo(KycStatus.PENDING);

        // Le header Location doit pointer vers la ressource
        assertThat(response.getHeaders().getLocation()).isNotNull();
        assertThat(response.getHeaders().getLocation().getPath())
                .isEqualTo("/api/users/" + response.getBody().id());
    }

    @Test
    @DisplayName("POST /api/users avec email en doublon → 409 Conflict")
    void should_reject_duplicate_email() {
        // Given : création d'un user
        CreateUserRequest first = new CreateUserRequest(
                "user1", "First", "User", "duplicate@test.fr", "secret123", UserRole.RENTER
        );
        restTemplate.postForEntity("/api/users", first, UserResponse.class);

        // When : on essaie avec le même email
        CreateUserRequest second = new CreateUserRequest(
                "user2", "Second", "User", "duplicate@test.fr", "secret123", UserRole.RENTER
        );
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/users", second, String.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).contains("déjà utilisé");
    }

    @Test
    @DisplayName("GET /api/users/{id} avec ID inconnu → 404 Not Found")
    void should_return_404_for_unknown_user() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/users/00000000-0000-0000-0000-000000000000", String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}