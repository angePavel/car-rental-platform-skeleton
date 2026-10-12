package com.carrental.platform.payment.application.port.in.provider;

public interface ReceiveProviderEventUseCase {

    /**
     * Enregistre l'événement et planifie son traitement asynchrone.
     *
     * @return false si cet événement avait déjà été reçu (le prestataire peut renvoyer le même)
     */
    boolean receive(ProviderEvent event);
}
