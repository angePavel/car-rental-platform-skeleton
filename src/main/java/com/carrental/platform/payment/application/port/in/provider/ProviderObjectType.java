package com.carrental.platform.payment.application.port.in.provider;

/**
 * Type d'objet du prestataire concerné par un événement, indépendamment du prestataire.
 */
public enum ProviderObjectType {
    /** Page de paiement. */
    CHECKOUT_SESSION,
    /** Paiement (empreinte / débit). */
    PAYMENT,
    REFUND
}
