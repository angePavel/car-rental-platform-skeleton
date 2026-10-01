package com.carrental.platform.user.application.service;

import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import com.carrental.platform.user.application.port.in.CreateUserCommand;
import com.carrental.platform.user.application.port.in.CreateUserUseCase;
import com.carrental.platform.user.application.port.in.UserQueryUseCase;
import com.carrental.platform.user.application.port.out.PasswordEncoderPort;
import com.carrental.platform.user.application.port.out.UserRepositoryPort;
import com.carrental.platform.user.domain.exception.EmailAlreadyUsedException;
import com.carrental.platform.user.domain.exception.UsernameAlreadyUsedException;
import com.carrental.platform.user.domain.model.KycStatus;
import com.carrental.platform.user.domain.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Implémentation des cas d'utilisation du module user.
 *
 * Cette classe NE CONTIENT AUCUN DÉTAIL TECHNIQUE :
 *   - pas de SQL
 *   - pas de HTTP
 *   - pas de JSON
 *   - pas de BCrypt directement
 *
 * Elle orchestre uniquement le domaine + les ports OUT.
 */
@Service
public class UserService implements CreateUserUseCase, UserQueryUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordEncoderPort passwordEncoder;

    public UserService(UserRepositoryPort userRepository,
                       PasswordEncoderPort passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ================================================================
    // CreateUserUseCase
    // ================================================================

    @Override
    @Transactional
    public User createUser(CreateUserCommand command) {
        // 1. Validation des invariants d'unicité
        if (userRepository.existsByEmail(command.email())) {
            throw new EmailAlreadyUsedException(command.email());
        }
        if (userRepository.findByUsername(command.username()).isPresent()) {
            throw new UsernameAlreadyUsedException(command.username());
        }

        // 2. Hachage du mot de passe (via le port)
        String hashedPassword = passwordEncoder.encode(command.rawPassword());

        // 3. Création de l'objet métier
        User newUser = new User(
                null,                              // ID sera généré par la persistance
                command.username(),
                command.firstname(),
                command.lastname(),
                command.email(),
                hashedPassword,
                command.role(),
                KycStatus.PENDING                  // Tout nouvel utilisateur démarre en PENDING
        );

        // 4. Persistance via le port
        return userRepository.save(newUser);
    }

    // ================================================================
    // UserQueryUseCase
    // ================================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(UUID id) {
        return userRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<User> findAll(PageQuery query) {
        return userRepository.findAll(query);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isUserVerified(UUID userId) {
        return userRepository.findById(userId)
                .map(User::isVerified)   // méthode métier définie sur le record User
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canRent(UUID userId) {
        return userRepository.findById(userId)
                .map(User::canRent)     // ← méthode métier du domaine User
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canOwn(UUID userId) {
        return userRepository.findById(userId)
                .map(User::canOwn)      // ← méthode métier du domaine User
                .orElse(false);
    }
}