package com.carrental.platform.payment.application.port.in.provider;

/**
 * Événement applicatif INTERNE : un événement du prestataire a été enregistré et attend
 * d'être traité. Publié via le registre d'événements Spring Modulith, il est durable
 * et rejoué en cas d'échec du traitement.
 */
public record ProviderEventReceived(ProviderObjectType objectType, String objectId) {
}
