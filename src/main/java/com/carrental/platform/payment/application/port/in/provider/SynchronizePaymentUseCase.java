package com.carrental.platform.payment.application.port.in.provider;

public interface SynchronizePaymentUseCase {

    /**
     * Relit l'objet chez le prestataire et aligne le paiement correspondant sur son état réel.
     * Idempotent : peut être appelé autant de fois que nécessaire, dans n'importe quel ordre.
     */
    void synchronize(ProviderObjectType objectType, String objectId);
}
