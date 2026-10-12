package com.carrental.platform;

import com.stripe.net.Webhook;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.UUID;

/**
 * Envoie à l'application des webhooks au format Stripe, SIGNÉS avec le même algorithme que
 * Stripe (méthode du SDK officiel) : le test traverse la vraie vérification de signature.
 */
public class StripeWebhookTestClient {

    public static final String WEBHOOK_SECRET = "whsec_test_integration_secret";
    private static final String PATH = "/api/payments/webhooks/stripe";

    private final TestRestTemplate restTemplate;

    public StripeWebhookTestClient(TestRestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /** Événement signé, horodaté maintenant. */
    public ResponseEntity<String> send(String eventType, String objectId) {
        return send(newEventId(), eventType, objectId);
    }

    /** Événement signé avec un id choisi (pour simuler une livraison en double). */
    public ResponseEntity<String> send(String eventId, String eventType, String objectId) {
        String payload = payload(eventId, eventType, objectId);
        return post(payload, sign(payload, WEBHOOK_SECRET, Instant.now()));
    }

    public ResponseEntity<String> sendSignedWith(String secret, String eventType, String objectId) {
        String payload = payload(newEventId(), eventType, objectId);
        return post(payload, sign(payload, secret, Instant.now()));
    }

    public ResponseEntity<String> sendSignedAt(Instant timestamp, String eventType, String objectId) {
        String payload = payload(newEventId(), eventType, objectId);
        return post(payload, sign(payload, WEBHOOK_SECRET, timestamp));
    }

    public ResponseEntity<String> post(String payload, String signatureHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (signatureHeader != null) {
            headers.set("Stripe-Signature", signatureHeader);
        }
        return restTemplate.postForEntity(PATH, new HttpEntity<>(payload, headers), String.class);
    }

    public static String payload(String eventId, String eventType, String objectId) {
        String objectKind = eventType.substring(0, eventType.lastIndexOf('.'));
        return """
                {"id":"%s","object":"event","api_version":"2026-09-30.endive","created":%d,\
                "data":{"object":{"id":"%s","object":"%s"}},\
                "livemode":false,"pending_webhooks":1,"request":{"id":null,"idempotency_key":null},"type":"%s"}"""
                .formatted(eventId, Instant.now().getEpochSecond(), objectId, objectKind, eventType);
    }

    public static String sign(String payload, String secret, Instant timestamp) {
        try {
            return Webhook.Signature.generateSignatureHeader(payload, secret, timestamp.getEpochSecond());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String newEventId() {
        return "evt_test_" + UUID.randomUUID();
    }
}
