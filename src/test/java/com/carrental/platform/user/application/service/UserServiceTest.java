package com.carrental.platform.user.application.service;

import com.carrental.platform.user.application.port.in.CreateUserCommand;
import com.carrental.platform.user.application.service.fake.FakePasswordEncoder;
import com.carrental.platform.user.application.service.fake.FakeUserRepository;
import com.carrental.platform.user.domain.exception.EmailAlreadyUsedException;
import com.carrental.platform.user.domain.exception.UsernameAlreadyUsedException;
import com.carrental.platform.user.domain.model.KycStatus;
import com.carrental.platform.user.domain.model.User;
import com.carrental.platform.user.domain.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("UserService - CreateUserUseCase")
class UserServiceCreateUserTest {

    private FakeUserRepository userRepository;
    private FakePasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        // Arrange : on instancie les fakes + le service à tester
        userRepository = new FakeUserRepository();
        passwordEncoder = new FakePasswordEncoder();
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Nested
    @DisplayName("Création réussie")
    class SuccessfulCreation {

        @Test
        @DisplayName("Doit créer un utilisateur avec un ID généré")
        void should_create_user_with_generated_id() {
            // Given
            CreateUserCommand command = new CreateUserCommand(
                    "jdoe", "John", "Doe", "john@doe.fr", "secret123", UserRole.RENTER
            );

            // When
            User created = userService.createUser(command);

            // Then
            assertThat(created.id()).isNotNull();
            assertThat(created.username()).isEqualTo("jdoe");
            assertThat(created.firstname()).isEqualTo("John");
            assertThat(created.lastname()).isEqualTo("Doe");
            assertThat(created.email()).isEqualTo("john@doe.fr");
        }

        @Test
        @DisplayName("Doit hacher le mot de passe avant la persistance")
        void should_hash_password_before_saving() {
            // Given
            CreateUserCommand command = new CreateUserCommand(
                    "jdoe", "John", "Doe", "john@doe.fr", "secret123", UserRole.RENTER
            );

            // When
            User created = userService.createUser(command);

            // Then
            assertThat(created.password())
                    .isEqualTo("ENCODED[secret123]")
                    .isNotEqualTo("secret123");   // jamais en clair
        }

        @Test
        @DisplayName("Doit initialiser le KYC à PENDING pour tout nouvel utilisateur")
        void should_set_kyc_status_to_pending() {
            // Given
            CreateUserCommand command = new CreateUserCommand(
                    "jdoe", "John", "Doe", "john@doe.fr", "secret123", UserRole.RENTER
            );

            // When
            User created = userService.createUser(command);

            // Then
            assertThat(created.kycStatus()).isEqualTo(KycStatus.PENDING);
        }

        @Test
        @DisplayName("Doit persister l'utilisateur dans le repository")
        void should_persist_user_in_repository() {
            // Given
            CreateUserCommand command = new CreateUserCommand(
                    "jdoe", "John", "Doe", "john@doe.fr", "secret123", UserRole.RENTER
            );

            // When
            User created = userService.createUser(command);

            // Then
            assertThat(userRepository.findById(created.id()))
                    .isPresent()
                    .get()
                    .extracting(User::email)
                    .isEqualTo("john@doe.fr");
        }
    }

    @Nested
    @DisplayName("Email déjà utilisé")
    class EmailAlreadyUsed {

        @Test
        @DisplayName("Doit lever EmailAlreadyUsedException")
        void should_throw_when_email_already_used() {
            // Given : un user existe déjà avec cet email
            userRepository.forceInsert(new User(
                    UUID.randomUUID(), "existing", "Old", "User",
                    "taken@doe.fr", "hash", UserRole.OWNER, KycStatus.VERIFIED
            ));

            CreateUserCommand command = new CreateUserCommand(
                    "newuser", "New", "User", "taken@doe.fr", "secret", UserRole.RENTER
            );

            // When / Then
            assertThatThrownBy(() -> userService.createUser(command))
                    .isInstanceOf(EmailAlreadyUsedException.class)
                    .hasMessageContaining("taken@doe.fr");
        }

        @Test
        @DisplayName("Ne doit PAS persister l'utilisateur en cas d'email déjà utilisé")
        void should_not_persist_when_email_already_used() {
            // Given
            userRepository.forceInsert(new User(
                    UUID.randomUUID(), "existing", "Old", "User",
                    "taken@doe.fr", "hash", UserRole.OWNER, KycStatus.VERIFIED
            ));

            CreateUserCommand command = new CreateUserCommand(
                    "newuser", "New", "User", "taken@doe.fr", "secret", UserRole.RENTER
            );

            // When
            try {
                userService.createUser(command);
            } catch (EmailAlreadyUsedException ignored) {
                // attendu
            }

            // Then : il n'y a toujours qu'UN seul utilisateur
            assertThat(userRepository.findAll()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Username déjà pris")
    class UsernameAlreadyUsed {

        @Test
        @DisplayName("Doit lever UsernameAlreadyUsedException")
        void should_throw_when_username_already_used() {
            // Given
            userRepository.forceInsert(new User(
                    UUID.randomUUID(), "jdoe", "Old", "User",
                    "old@doe.fr", "hash", UserRole.OWNER, KycStatus.VERIFIED
            ));

            CreateUserCommand command = new CreateUserCommand(
                    "jdoe", "New", "User", "new@doe.fr", "secret", UserRole.RENTER
            );

            // When / Then
            assertThatThrownBy(() -> userService.createUser(command))
                    .isInstanceOf(UsernameAlreadyUsedException.class)
                    .hasMessageContaining("jdoe");
        }
    }
}