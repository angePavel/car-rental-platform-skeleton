package com.carrental.platform.payment.application.port.out;

/**
 * Mémoire des événements du prestataire déjà reçus.
 * Le prestataire livre "au moins une fois" : sans cette mémoire, un même webhook
 * pourrait être traité plusieurs fois.
 */
public interface ProcessedProviderEventPort {

    /**
     * @return true si l'événement est nouveau (et désormais marqué), false s'il avait déjà été reçu
     */
    boolean markAsProcessed(String eventId);
}
