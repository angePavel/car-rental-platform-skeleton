package com.carrental.platform.user.application.service;

import com.carrental.platform.user.application.service.fake.FakePasswordEncoder;
import com.carrental.platform.user.application.service.fake.FakeUserRepository;
import com.carrental.platform.user.domain.model.KycStatus;
import com.carrental.platform.user.domain.model.User;
import com.carrental.platform.user.domain.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserService - UserQueryUseCase")
class UserServiceQueryTest {

    private FakeUserRepository userRepository;
    private UserService userService;

    private UUID verifiedUserId;
    private UUID pendingUserId;

    @BeforeEach
    void setUp() {
        userRepository = new FakeUserRepository();
        userService = new UserService(userRepository, new FakePasswordEncoder());

        // Préparation d'un état de test commun
        User verified = userRepository.save(new User(
                null, "verified", "Alice", "D", "alice@doe.fr", "hash",
                UserRole.BOTH, KycStatus.VERIFIED
        ));
        User pending = userRepository.save(new User(
                null, "pending", "Bob", "D", "bob@doe.fr", "hash",
                UserRole.RENTER, KycStatus.PENDING
        ));
        verifiedUserId = verified.id();
        pendingUserId = pending.id();
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("Doit retourner l'utilisateur quand il existe")
        void should_return_user_when_exists() {
            assertThat(userService.findById(verifiedUserId))
                    .isPresent()
                    .get()
                    .extracting(User::username)
                    .isEqualTo("verified");
        }

        @Test
        @DisplayName("Doit retourner un Optional vide quand l'utilisateur n'existe pas")
        void should_return_empty_when_not_exists() {
            assertThat(userService.findById(UUID.randomUUID())).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByEmail")
    class FindByEmail {

        @Test
        @DisplayName("Doit retourner l'utilisateur correspondant à l'email")
        void should_return_user_by_email() {
            assertThat(userService.findByEmail("alice@doe.fr"))
                    .isPresent()
                    .get()
                    .extracting(User::username)
                    .isEqualTo("verified");
        }

        @Test
        @DisplayName("Doit retourner un Optional vide pour un email inconnu")
        void should_return_empty_for_unknown_email() {
            assertThat(userService.findByEmail("unknown@doe.fr")).isEmpty();
        }
    }

    @Nested
    @DisplayName("isUserVerified (cas d'usage inter-modules)")
    class IsUserVerified {

        @Test
        @DisplayName("Doit retourner TRUE pour un utilisateur vérifié KYC")
        void should_return_true_for_verified_user() {
            assertThat(userService.isUserVerified(verifiedUserId)).isTrue();
        }

        @Test
        @DisplayName("Doit retourner FALSE pour un utilisateur en attente KYC")
        void should_return_false_for_pending_user() {
            assertThat(userService.isUserVerified(pendingUserId)).isFalse();
        }

        @Test
        @DisplayName("Doit retourner FALSE pour un utilisateur inconnu")
        void should_return_false_for_unknown_user() {
            assertThat(userService.isUserVerified(UUID.randomUUID())).isFalse();
        }
    }
}