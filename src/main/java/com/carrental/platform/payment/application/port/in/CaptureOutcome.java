package com.carrental.platform.payment.application.port.in;

/**
 * Résultat d'une demande de débit.
 *
 * ⚠️ Un résultat plutôt qu'une exception : un débit refusé (empreinte expirée…) est un
 * cas métier attendu, que l'appelant doit traiter (ex. annuler la réservation).
 */
public enum CaptureOutcome {
    CAPTURED,
    FAILED
}
