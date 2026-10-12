package com.carrental.platform.payment.domain.exception;

/**
 * Le prestataire de paiement n'a pas pu traiter la demande (réseau, panne, clé invalide…).
 *
 * ⚠️ Erreur TECHNIQUE, pas une règle métier : elle n'hérite donc pas de DomainException
 * et se traduit par un 503 (le client peut réessayer), jamais par un 4xx.
 * Le message ne contient aucun détail du prestataire : ceux-ci sont dans la cause, pour les logs.
 */
public class PaymentProviderUnavailableException extends RuntimeException {

    public PaymentProviderUnavailableException(String operation, Throwable cause) {
        super("Le prestataire de paiement est indisponible (" + operation + ")", cause);
    }
}
