package com.carrental.platform.user.application.port.in;

import com.carrental.platform.user.domain.model.User;

/**
 * Port d'entrée : cas d'utilisation "créer un utilisateur".
 * Exposé aux adapters d'entrée (web, événements, tests...).
 */
public interface CreateUserUseCase {

    /**
     * Crée un nouvel utilisateur dans le système.
     * @throws com.carrental.platform.user.domain.exception.EmailAlreadyUsedException si l'email existe déjà
     * @throws com.carrental.platform.user.domain.exception.UsernameAlreadyUsedException si le username existe déjà
     */
    User createUser(CreateUserCommand command);
}