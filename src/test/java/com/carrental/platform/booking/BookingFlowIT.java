package com.carrental.platform.booking;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.StripeWebhookTestClient;
import com.carrental.platform.booking.adapter.in.web.dto.BookingResponse;
import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import com.carrental.platform.booking.application.port.in.internal.ExpireOverdueBookingsUseCase;
import com.carrental.platform.booking.domain.model.BookingStatus;
import com.carrental.platform.payment.application.service.fake.FakePaymentProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Test d'intégration end-to-end du parcours de réservation avec paiement à empreinte :
 *
 *   POST /api/bookings → réservation AWAITING_PAYMENT + page de paiement (faux prestataire)
 *   → le client paie (simulé chez le "prestataire") → webhook SIGNÉ → payment AUTHORIZED
 *   → (async) booking PENDING → PATCH /confirm → débit → CONFIRMED
 *   … et chaque étape déclenche ses notifications (module notification).
 *
 * ⚠️ On utilise Awaitility car les listeners sont ASYNCHRONES.
 * ⚠️ La classe n'est PAS @Transactional : les listeners @ApplicationModuleListener
 *    ne s'exécutent qu'APRÈS le commit de la transaction émettrice.
 * ⚠️ Les vérifications passent par SQL (JdbcTemplate) : le test observe le résultat
 *    en base sans dépendre des classes internes des modules notification et payment.
 */
@DisplayName("Flow complet : réservation → paiement à empreinte → confirmation → notifications")
class BookingFlowIT extends AbstractIntegrationTest {

    private static final Duration ASYNC_TIMEOUT = Duration.ofSeconds(10);
    private static final BigDecimal DAILY_PRICE = new BigDecimal("50.00");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FakePaymentProvider paymentProvider;

    @Autowired
    private ExpireOverdueBookingsUseCase expireOverdueBookings;

    private StripeWebhookTestClient webhooks;

    private UUID ownerId;
    private UUID renterId;
    private UUID vehicleId;

    // 2 jours pleins, à heure ronde → prix attendu = 2 × 50 € = 100 €
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        webhooks = new StripeWebhookTestClient(restTemplate);
        BookingTestData testData = new BookingTestData(jdbcTemplate);
        ownerId = testData.insertVerifiedUser("OWNER");
        renterId = testData.insertVerifiedUser("RENTER");
        vehicleId = testData.insertAvailableVehicle(ownerId, DAILY_PRICE);

        start = LocalDateTime.now().plusDays(5).truncatedTo(ChronoUnit.HOURS);
        end = start.plusDays(2);
    }

    // ================================================================
    // Création
    // ================================================================

    @Test
    @DisplayName("POST /api/bookings → 201 AWAITING_PAYMENT + lien de paiement envoyé au locataire, propriétaire pas encore dérangé")
    void should_create_booking_awaiting_payment_and_send_payment_link() {
        ResponseEntity<BookingResponse> response = createBooking(UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        BookingResponse booking = response.getBody();
        assertThat(booking.status()).isEqualTo(BookingStatus.AWAITING_PAYMENT);
        assertThat(booking.totalPrice()).isEqualByComparingTo("100.00");
        assertThat(booking.paymentUrl()).isNotNull();
        assertThat(booking.paymentDeadline()).isNotNull();
        assertThat(paymentStatus(booking.id())).isEqualTo("AWAITING_AUTHORIZATION");

        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(notificationTypesFor(renterId)).containsExactly("PAYMENT_REQUESTED"));
        assertThat(notificationMessage(renterId, "PAYMENT_REQUESTED")).contains(booking.paymentUrl().toString());
        assertThat(notificationTypesFor(ownerId)).isEmpty();
    }

    @Test
    @DisplayName("Même clientRequestId envoyé 2 fois → une seule réservation et le même lien de paiement")
    void should_return_same_booking_when_request_is_replayed() {
        UUID clientRequestId = UUID.randomUUID();

        BookingResponse first = createBooking(clientRequestId).getBody();
        BookingResponse second = createBooking(clientRequestId).getBody();

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.paymentUrl()).isEqualTo(first.paymentUrl());
        assertThat(count("SELECT COUNT(*) FROM bookings WHERE vehicle_id = ?", vehicleId)).isEqualTo(1L);
        assertThat(count("SELECT COUNT(*) FROM payments WHERE reference_id = ?", first.id())).isEqualTo(1L);
    }

    @Test
    @DisplayName("Créneau tenu pendant le paiement → une seconde réservation qui chevauche reçoit 409")
    void should_reject_overlapping_booking_with_409() {
        createBooking(UUID.randomUUID());   // en attente de paiement : le créneau est déjà tenu

        CreateBookingRequest overlapping = new CreateBookingRequest(
                vehicleId, renterId, start.plusDays(1), end.plusDays(1), UUID.randomUUID());
        ResponseEntity<String> response = restTemplate.postForEntity("/api/bookings", overlapping, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).contains("errors/vehicle-not-available");
    }

    @Test
    @DisplayName("Date de fin avant le début → 400 avec l'erreur sur le champ endDate")
    void should_reject_end_before_start_with_400() {
        CreateBookingRequest invalid = new CreateBookingRequest(
                vehicleId, renterId, start, start.minusHours(1), UUID.randomUUID());

        ResponseEntity<String> response = restTemplate.postForEntity("/api/bookings", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("\"endDate\"");
    }

    // ================================================================
    // Parcours nominal
    // ================================================================

    @Test
    @DisplayName("Paiement → empreinte (webhook signé) → demande au propriétaire → confirmation → débit")
    void should_complete_full_payment_flow() {
        UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();

        // Le client paie sur la page du prestataire ; le prestataire nous prévient par webhook signé
        customerPaysAndStripeNotifies(bookingId);

        // → la demande part chez le propriétaire, avec une échéance
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(bookingStatus(bookingId)).isEqualTo("PENDING"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT confirmation_deadline IS NOT NULL FROM bookings WHERE id = ?", Boolean.class, bookingId)).isTrue();
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(notificationTypesFor(ownerId)).containsExactly("BOOKING_AWAITING_CONFIRMATION"));

        // Le propriétaire confirme → le paiement est débité
        ResponseEntity<BookingResponse> confirmed = confirm(bookingId, BookingResponse.class);
        assertThat(confirmed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(confirmed.getBody().status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(paymentStatus(bookingId)).isEqualTo("CAPTURED");

        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(notificationTypesFor(renterId)).containsExactlyInAnyOrder(
                        "PAYMENT_REQUESTED", "PAYMENT_AUTHORIZED", "BOOKING_CONFIRMED", "PAYMENT_RECEIVED"));
    }

    @Test
    @DisplayName("Confirmation impossible tant que le locataire n'a pas payé → 409")
    void should_not_confirm_unpaid_booking() {
        UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();

        ResponseEntity<String> response = confirm(bookingId, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(paymentStatus(bookingId)).isEqualTo("AWAITING_AUTHORIZATION");
    }

    // ================================================================
    // Annulations
    // ================================================================

    @Nested
    @DisplayName("Annulation par l'utilisateur")
    class Cancellation {

        @Test
        @DisplayName("Avant paiement → page de paiement fermée, aucun message sur l'argent")
        void should_close_payment_page_when_cancelled_before_payment() {
            UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();

            assertThat(cancel(bookingId).getStatusCode()).isEqualTo(HttpStatus.OK);

            assertThat(paymentStatus(bookingId)).isEqualTo("CANCELLED");
            await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                    assertThat(notificationTypesFor(renterId))
                            .containsExactlyInAnyOrder("PAYMENT_REQUESTED", "BOOKING_CANCELLED"));
            assertThat(notificationTypesFor(ownerId)).isEmpty();
        }

        @Test
        @DisplayName("Fonds bloqués → empreinte libérée, locataire et propriétaire prévenus")
        void should_release_authorization_when_cancelled_before_confirmation() {
            UUID bookingId = paidBookingAwaitingOwner();

            assertThat(cancel(bookingId).getStatusCode()).isEqualTo(HttpStatus.OK);

            assertThat(paymentStatus(bookingId)).isEqualTo("CANCELLED");
            await().atMost(ASYNC_TIMEOUT).untilAsserted(() -> {
                assertThat(notificationTypesFor(renterId)).containsExactlyInAnyOrder(
                        "PAYMENT_REQUESTED", "PAYMENT_AUTHORIZED", "BOOKING_CANCELLED", "PAYMENT_RELEASED");
                assertThat(notificationTypesFor(ownerId)).containsExactlyInAnyOrder(
                        "BOOKING_AWAITING_CONFIRMATION", "BOOKING_CANCELLED");
            });
        }

        @Test
        @DisplayName("Déjà débitée → remboursement intégral et notification de remboursement")
        void should_refund_when_cancelled_after_confirmation() {
            UUID bookingId = paidBookingAwaitingOwner();
            confirm(bookingId, BookingResponse.class);

            assertThat(cancel(bookingId).getStatusCode()).isEqualTo(HttpStatus.OK);

            assertThat(paymentStatus(bookingId)).isEqualTo("REFUNDED");
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT refunded_amount FROM payments WHERE reference_id = ?", BigDecimal.class, bookingId))
                    .isEqualByComparingTo("100.00");
            await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                    assertThat(notificationTypesFor(renterId)).contains("BOOKING_CANCELLED", "PAYMENT_REFUNDED"));
        }
    }

    // ================================================================
    // Échéances et échecs
    // ================================================================

    @Nested
    @DisplayName("Échéances et échecs de paiement")
    class DeadlinesAndFailures {

        @Test
        @DisplayName("Page de paiement expirée (webhook) → réservation annulée, créneau libéré")
        void should_cancel_when_checkout_expires() {
            UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();
            String sessionId = paymentProvider.sessionIdFor(bookingId).orElseThrow();

            paymentProvider.checkoutExpires(sessionId);
            webhooks.send("checkout.session.expired", sessionId);

            await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                    assertThat(bookingStatus(bookingId)).isEqualTo("CANCELLED"));
            await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                    assertThat(notificationMessage(renterId, "BOOKING_CANCELLED")).contains("pas été finalisé"));

            // Le créneau est de nouveau réservable
            assertThat(createBooking(UUID.randomUUID()).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        }

        @Test
        @DisplayName("Propriétaire muet au-delà de l'échéance → annulée, empreinte libérée")
        void should_cancel_when_owner_does_not_confirm_in_time() {
            UUID bookingId = paidBookingAwaitingOwner();
            jdbcTemplate.update(
                    "UPDATE bookings SET confirmation_deadline = NOW() - INTERVAL '1 minute' WHERE id = ?", bookingId);

            assertThat(expireOverdueBookings.findOverdueBookingIds()).contains(bookingId);
            expireOverdueBookings.expireIfOverdue(bookingId);

            assertThat(bookingStatus(bookingId)).isEqualTo("CANCELLED");
            assertThat(paymentStatus(bookingId)).isEqualTo("CANCELLED");
            await().atMost(ASYNC_TIMEOUT).untilAsserted(() -> {
                assertThat(notificationTypesFor(renterId)).contains("BOOKING_CANCELLED", "PAYMENT_RELEASED");
                assertThat(notificationMessage(ownerId, "BOOKING_CANCELLED")).contains("pas confirmée dans le délai");
            });
        }

        @Test
        @DisplayName("Empreinte expirée à la banque au moment de confirmer → 409, réservation annulée")
        void should_cancel_with_409_when_capture_fails() {
            UUID bookingId = paidBookingAwaitingOwner();
            String providerPaymentId = jdbcTemplate.queryForObject(
                    "SELECT provider_payment_id FROM payments WHERE reference_id = ?", String.class, bookingId);
            paymentProvider.expireAuthorization(providerPaymentId);

            ResponseEntity<String> response = confirm(bookingId, String.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(response.getBody()).contains("errors/booking-payment-failed");
            assertThat(bookingStatus(bookingId)).isEqualTo("CANCELLED");
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT cancellation_reason FROM payments WHERE reference_id = ?", String.class, bookingId))
                    .isEqualTo("AUTHORIZATION_EXPIRED");
            await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                    assertThat(notificationTypesFor(ownerId)).contains("BOOKING_CANCELLED"));
        }
    }

    // ================================================================
    // Helpers
    // ================================================================

    private ResponseEntity<BookingResponse> createBooking(UUID clientRequestId) {
        CreateBookingRequest request = new CreateBookingRequest(vehicleId, renterId, start, end, clientRequestId);
        return restTemplate.postForEntity("/api/bookings", request, BookingResponse.class);
    }

    private <T> ResponseEntity<T> confirm(UUID bookingId, Class<T> responseType) {
        return restTemplate.exchange("/api/bookings/" + bookingId + "/confirm", HttpMethod.PATCH, null, responseType);
    }

    private ResponseEntity<String> cancel(UUID bookingId) {
        return restTemplate.exchange("/api/bookings/" + bookingId + "/cancel", HttpMethod.PATCH, null, String.class);
    }

    /** Ce qui se passe hors de l'application : le client paie, puis le prestataire envoie son webhook. */
    private void customerPaysAndStripeNotifies(UUID bookingId) {
        String sessionId = paymentProvider.sessionIdFor(bookingId).orElseThrow();
        paymentProvider.customerPays(sessionId);
        ResponseEntity<String> response = webhooks.send("checkout.session.completed", sessionId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private UUID paidBookingAwaitingOwner() {
        UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();
        customerPaysAndStripeNotifies(bookingId);
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(bookingStatus(bookingId)).isEqualTo("PENDING"));
        return bookingId;
    }

    private String bookingStatus(UUID bookingId) {
        return jdbcTemplate.queryForObject("SELECT status FROM bookings WHERE id = ?", String.class, bookingId);
    }

    private String paymentStatus(UUID bookingId) {
        return jdbcTemplate.queryForObject("SELECT status FROM payments WHERE reference_id = ?", String.class, bookingId);
    }

    private List<String> notificationTypesFor(UUID recipientId) {
        return jdbcTemplate.queryForList(
                "SELECT type FROM notifications WHERE recipient_id = ?", String.class, recipientId);
    }

    private String notificationMessage(UUID recipientId, String type) {
        return jdbcTemplate.queryForObject(
                "SELECT message FROM notifications WHERE recipient_id = ? AND type = ?", String.class, recipientId, type);
    }

    private long count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Long.class, args);
    }
}
