package com.carrental.platform.payment.adapter.in.webhook;

import com.carrental.platform.payment.application.port.in.provider.ProviderEvent;
import com.carrental.platform.payment.application.port.in.provider.ProviderObjectType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Optional;

/**
 * Traduit un événement Stripe en événement neutre (type d'objet + identifiant).
 *
 * ⚠️ On ne lit QUE l'identifiant de l'objet, pas son contenu : le traitement relit l'objet
 * chez Stripe. Ainsi peu importe la version d'API utilisée pour le webhook, ou l'ordre d'arrivée.
 */
@Component
public class StripeEventTranslator {

    private static final Map<String, ProviderObjectType> HANDLED_EVENTS = Map.ofEntries(
            // Page de paiement validée (empreinte posée) ou expirée sans paiement
            Map.entry("checkout.session.completed", ProviderObjectType.CHECKOUT_SESSION),
            Map.entry("checkout.session.expired", ProviderObjectType.CHECKOUT_SESSION),
            // Empreinte posée, débitée, libérée ou expirée
            Map.entry("payment_intent.amount_capturable_updated", ProviderObjectType.PAYMENT),
            Map.entry("payment_intent.succeeded", ProviderObjectType.PAYMENT),
            Map.entry("payment_intent.canceled", ProviderObjectType.PAYMENT),
            // Remboursement : un "succeeded" peut encore échouer plus tard (refund.failed)
            Map.entry("refund.created", ProviderObjectType.REFUND),
            Map.entry("refund.updated", ProviderObjectType.REFUND),
            Map.entry("refund.failed", ProviderObjectType.REFUND)
    );

    /**
     * @return vide si l'événement ne nous intéresse pas (Stripe en envoie beaucoup d'autres)
     */
    public Optional<ProviderEvent> translate(String eventId, String eventType, String dataObjectJson) {
        ProviderObjectType objectType = HANDLED_EVENTS.get(eventType);
        if (objectType == null) {
            return Optional.empty();
        }
        return objectId(dataObjectJson).map(id -> new ProviderEvent(eventId, objectType, id));
    }

    private static Optional<String> objectId(String json) {
        if (json == null) {
            return Optional.empty();
        }
        try {
            JsonNode id = JsonMapper.shared().readTree(json).get("id");
            return id != null && id.isString() ? Optional.of(id.stringValue()) : Optional.empty();
        } catch (JacksonException e) {
            return Optional.empty();
        }
    }
}
