package com.carrental.platform.shared.domain.exception;

/**
 * Paramètres de pagination invalides (page négative, taille hors limites).
 */
public class InvalidPageQueryException extends DomainException {

    public InvalidPageQueryException(String message) {
        super(message);
    }
}
