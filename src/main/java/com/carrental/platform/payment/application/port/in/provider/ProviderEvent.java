package com.carrental.platform.payment.application.port.in.provider;

import java.util.Objects;

/**
 * Événement reçu du prestataire, traduit en termes neutres par l'adapter webhook.
 *
 * ⚠️ Volontairement minimal (type + identifiant de l'objet) : le contenu du webhook
 * n'est qu'un SIGNAL. Le traitement relit l'objet chez le prestataire, seule source de vérité.
 */
public record ProviderEvent(String eventId, ProviderObjectType objectType, String objectId) {

    public ProviderEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(objectType, "objectType");
        Objects.requireNonNull(objectId, "objectId");
    }
}
