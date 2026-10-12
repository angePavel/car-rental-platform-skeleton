package com.carrental.platform.payment.adapter.in.webhook;

import com.carrental.platform.payment.application.port.in.provider.ReceiveProviderEventUseCase;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Point d'entrée des webhooks Stripe.
 *
 * ⚠️ SÉCURITÉ : cet endpoint est public (Stripe ne peut pas s'authentifier autrement).
 * La seule preuve qu'un appel vient bien de Stripe est la SIGNATURE HMAC de l'en-tête
 * Stripe-Signature, calculée sur le corps BRUT avec notre secret :
 *   - signature absente ou invalide → 400, sans aucun détail, et rien n'est traité ;
 *   - signature trop ancienne (tolérance 5 min) → rejetée : protège du rejeu d'une requête interceptée ;
 *   - le corps est reçu en String et vérifié AVANT toute désérialisation (le moindre octet modifié
 *     invalide la signature).
 *
 * ⚠️ Répondre VITE : Stripe (et la redirection du client après paiement) attend notre réponse.
 * On se contente d'enregistrer l'événement ; le traitement se fait en asynchrone.
 */
@RestController
public class StripeWebhookController {

    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    static final String SIGNATURE_HEADER = "Stripe-Signature";

    private final StripeWebhookProperties properties;
    private final StripeEventTranslator translator;
    private final ReceiveProviderEventUseCase receiveProviderEvent;

    public StripeWebhookController(StripeWebhookProperties properties,
                                   StripeEventTranslator translator,
                                   ReceiveProviderEventUseCase receiveProviderEvent) {
        this.properties = properties;
        this.translator = translator;
        this.receiveProviderEvent = receiveProviderEvent;
    }

    @PostMapping("/api/payments/webhooks/stripe")
    public ResponseEntity<Void> handle(@RequestBody String payload,
                                       @RequestHeader(value = SIGNATURE_HEADER, required = false) String signature) {
        if (signature == null || signature.isBlank()) {
            log.warn("Webhook Stripe rejeté : en-tête {} absent", SIGNATURE_HEADER);
            return ResponseEntity.badRequest().build();
        }

        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, properties.webhookSecret(),
                    properties.webhookTolerance().toSeconds());
        } catch (SignatureVerificationException e) {
            // La signature est vérifiée AVANT de lire le JSON : un corps forgé n'est jamais interprété
            log.warn("Webhook Stripe rejeté : signature invalide ou expirée");
            return ResponseEntity.badRequest().build();
        }

        translator.translate(event.getId(), event.getType(), event.getDataObjectDeserializer().getRawJson())
                .ifPresentOrElse(
                        receiveProviderEvent::receive,
                        () -> log.debug("Webhook Stripe ignoré (type non traité) : {}", event.getType()));

        return ResponseEntity.ok().build();
    }
}
