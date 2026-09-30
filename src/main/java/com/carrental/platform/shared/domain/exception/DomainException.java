package com.carrental.platform.shared.domain.exception;

/**
 * Classe de base pour toutes les exceptions métier du domaine.
 * Permet de distinguer les erreurs MÉTIER (attendues) des erreurs TECHNIQUES.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}