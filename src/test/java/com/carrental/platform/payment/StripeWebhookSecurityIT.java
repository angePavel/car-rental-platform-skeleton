package com.carrental.platform.payment;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.StripeWebhookTestClient;
import com.carrental.platform.booking.BookingTestData;
import com.carrental.platform.payment.application.port.in.OpenPaymentCommand;
import com.carrental.platform.payment.application.port.in.OpenPaymentUseCase;
import com.carrental.platform.payment.application.service.fake.FakePaymentProvider;
import com.carrental.platform.shared.domain.model.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Sécurité et robustesse de l'endpoint des webhooks Stripe :
 * seule une requête correctement signée et récente est prise en compte, une seule fois.
 */
@DisplayName("Webhook Stripe - signature, rejeu, doublons")
class StripeWebhookSecurityIT extends AbstractIntegrationTest {

    private static final Duration ASYNC_TIMEOUT = Duration.ofSeconds(10);

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OpenPaymentUseCase openPayment;

    @Autowired
    private FakePaymentProvider paymentProvider;

    private StripeWebhookTestClient webhooks;
    private UUID reference;
    private UUID payerId;
    private String sessionId;

    @BeforeEach
    void setUp() {
        webhooks = new StripeWebhookTestClient(restTemplate);
        reference = UUID.randomUUID();
        payerId = new BookingTestData(jdbcTemplate).insertVerifiedUser("RENTER");
        openPayment.open(new OpenPaymentCommand(reference, payerId, Money.of(new BigDecimal("80.00"), "EUR"),
                "Test webhook", Instant.now().plus(Duration.ofHours(1))));
        sessionId = paymentProvider.sessionIdFor(reference).orElseThrow();
        paymentProvider.customerPays(sessionId);   // le client a payé : seul un webhook valide doit le faire savoir
    }

    @Test
    @DisplayName("Webhook correctement signé → 200 et paiement autorisé")
    void should_accept_valid_signature() {
        assertThat(webhooks.send("checkout.session.completed", sessionId).getStatusCode()).isEqualTo(HttpStatus.OK);

        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(paymentStatus()).isEqualTo("AUTHORIZED"));
    }

    @Test
    @DisplayName("Signé avec un autre secret → 400, rien n'est traité")
    void should_reject_wrong_secret() {
        var response = webhooks.sendSignedWith("whsec_pirate", "checkout.session.completed", sessionId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertNothingProcessed();
    }

    @Test
    @DisplayName("Sans en-tête Stripe-Signature → 400")
    void should_reject_missing_signature() {
        String payload = StripeWebhookTestClient.payload("evt_test_" + UUID.randomUUID(),
                "checkout.session.completed", sessionId);

        assertThat(webhooks.post(payload, null).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertNothingProcessed();
    }

    @Test
    @DisplayName("Corps modifié après signature → 400")
    void should_reject_tampered_payload() {
        String payload = StripeWebhookTestClient.payload("evt_test_" + UUID.randomUUID(),
                "checkout.session.completed", sessionId);
        String signature = StripeWebhookTestClient.sign(payload, StripeWebhookTestClient.WEBHOOK_SECRET, Instant.now());

        var response = webhooks.post(payload.replace(sessionId, "cs_autre_session"), signature);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertNothingProcessed();
    }

    @Test
    @DisplayName("Signature trop ancienne (requête rejouée) → 400")
    void should_reject_replayed_old_request() {
        var response = webhooks.sendSignedAt(Instant.now().minus(Duration.ofMinutes(10)),
                "checkout.session.completed", sessionId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertNothingProcessed();
    }

    @Test
    @DisplayName("Même événement livré deux fois → traité une seule fois")
    void should_process_duplicate_delivery_once() {
        String eventId = "evt_test_" + UUID.randomUUID();

        webhooks.send(eventId, "checkout.session.completed", sessionId);
        webhooks.send(eventId, "checkout.session.completed", sessionId);

        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(notificationTypes()).containsExactlyInAnyOrder("PAYMENT_REQUESTED", "PAYMENT_AUTHORIZED"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payment_provider_events WHERE event_id = ?", Long.class, eventId)).isEqualTo(1L);
    }

    @Test
    @DisplayName("Type d'événement non traité → 200 (Stripe ne doit pas réessayer), ignoré")
    void should_acknowledge_and_ignore_unhandled_events() {
        assertThat(webhooks.send("customer.created", "cus_123").getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private void assertNothingProcessed() {
        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(2)).untilAsserted(() ->
                assertThat(paymentStatus()).isEqualTo("AWAITING_AUTHORIZATION"));
    }

    private String paymentStatus() {
        return jdbcTemplate.queryForObject("SELECT status FROM payments WHERE reference_id = ?", String.class, reference);
    }

    private java.util.List<String> notificationTypes() {
        return jdbcTemplate.queryForList("SELECT type FROM notifications WHERE recipient_id = ?", String.class, payerId);
    }
}
