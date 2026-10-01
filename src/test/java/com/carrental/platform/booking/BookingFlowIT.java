package com.carrental.platform.booking;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.booking.adapter.in.web.dto.BookingResponse;
import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
 * Test d'intégration end-to-end du workflow complet :
 *   HTTP POST /api/bookings → BookingService → publishEvent
 *   → (async) BookingCreatedListener → NotificationService → INSERT notifications
 *
 * ⚠️ On utilise Awaitility car le listener est ASYNCHRONE.
 * ⚠️ La classe n'est PAS @Transactional : les listeners @ApplicationModuleListener
 *    ne s'exécutent qu'APRÈS le commit de la transaction émettrice.
 *    Un test transactionnel (rollback à la fin) ne verrait jamais aucun event traité.
 * ⚠️ Les vérifications passent par SQL (JdbcTemplate) : le test observe le résultat
 *    en base sans dépendre des classes internes des modules notification et payment.
 */
@DisplayName("Flow complet : POST booking → event → notification")
class BookingFlowIT extends AbstractIntegrationTest {

    private static final Duration ASYNC_TIMEOUT = Duration.ofSeconds(10);
    private static final BigDecimal DAILY_PRICE = new BigDecimal("50.00");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID ownerId;
    private UUID renterId;
    private UUID vehicleId;

    // 2 jours pleins, à heure ronde → prix attendu = 2 × 50 € = 100 €
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        BookingTestData testData = new BookingTestData(jdbcTemplate);
        ownerId = testData.insertVerifiedUser("OWNER");
        renterId = testData.insertVerifiedUser("RENTER");
        vehicleId = testData.insertAvailableVehicle(ownerId, DAILY_PRICE);

        start = LocalDateTime.now().plusDays(5).truncatedTo(ChronoUnit.HOURS);
        end = start.plusDays(2);
    }

    @Test
    @DisplayName("POST /api/bookings → 201 PENDING + notifications au locataire ET au propriétaire")
    void should_create_booking_and_notify_renter_and_owner() {
        // When
        ResponseEntity<BookingResponse> response = createBooking(UUID.randomUUID());

        // Then : réponse HTTP synchrone
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        BookingResponse booking = response.getBody();
        assertThat(booking).isNotNull();
        assertThat(booking.id()).isNotNull();
        assertThat(booking.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(booking.totalPrice()).isEqualByComparingTo("100.00");
        assertThat(response.getHeaders().getLocation()).isNotNull();
        assertThat(response.getHeaders().getLocation().getPath())
                .isEqualTo("/api/bookings/" + booking.id());

        // Then : effets ASYNCHRONES (listener du module notification)
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() -> {
            assertThat(notificationTypesFor(renterId)).containsExactly("BOOKING_CREATED");
            assertThat(notificationTypesFor(ownerId)).containsExactly("BOOKING_CREATED");
        });
    }

    @Test
    @DisplayName("PATCH /confirm → CONFIRMED + paiement SUCCESS + notifications de confirmation et de paiement")
    void should_confirm_booking_then_pay_and_notify() {
        // Given
        UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();

        // When
        ResponseEntity<BookingResponse> response = restTemplate.exchange(
                "/api/bookings/" + bookingId + "/confirm", HttpMethod.PATCH, null, BookingResponse.class);

        // Then : réponse HTTP synchrone
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().status()).isEqualTo(BookingStatus.CONFIRMED);

        // Then : BookingConfirmedEvent a déclenché le paiement (module payment)…
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(jdbcTemplate.queryForList(
                        "SELECT status FROM payments WHERE booking_id = ?", String.class, bookingId))
                        .containsExactly("SUCCESS"));

        // … puis le module notification a réagi aux DEUX événements :
        //   BookingConfirmedEvent (booking) et PaymentSucceededEvent (payment)
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(notificationTypesFor(renterId))
                        .containsExactlyInAnyOrder("BOOKING_CREATED", "BOOKING_CONFIRMED", "PAYMENT_RECEIVED"));

        // Le montant payé est celui de la réservation
        BigDecimal paidAmount = jdbcTemplate.queryForObject(
                "SELECT amount FROM payments WHERE booking_id = ?", BigDecimal.class, bookingId);
        assertThat(paidAmount).isEqualByComparingTo("100.00");

        // La notification de paiement cite la transaction réellement enregistrée par payment
        String transactionId = jdbcTemplate.queryForObject(
                "SELECT transaction_id FROM payments WHERE booking_id = ?", String.class, bookingId);
        String paymentMessage = jdbcTemplate.queryForObject(
                "SELECT message FROM notifications WHERE recipient_id = ? AND type = 'PAYMENT_RECEIVED'",
                String.class, renterId);
        assertThat(paymentMessage).contains(transactionId).contains("100.00 EUR");
    }

    @Test
    @DisplayName("Paiement refusé → paiement FAILED et aucune notification de paiement reçu")
    void should_not_notify_payment_received_when_payment_fails() {
        // Given : 2 jours à 333,33 € = 666,66 €, montant que le faux PSP refuse toujours
        UUID expensiveVehicleId = new BookingTestData(jdbcTemplate)
                .insertAvailableVehicle(ownerId, new BigDecimal("333.33"));
        UUID bookingId = restTemplate.postForEntity("/api/bookings",
                new CreateBookingRequest(expensiveVehicleId, renterId, start, end, UUID.randomUUID()),
                BookingResponse.class).getBody().id();

        // When
        restTemplate.exchange("/api/bookings/" + bookingId + "/confirm", HttpMethod.PATCH, null, BookingResponse.class);

        // Then : le paiement est bien passé en échec…
        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(jdbcTemplate.queryForList(
                        "SELECT status FROM payments WHERE booking_id = ?", String.class, bookingId))
                        .containsExactly("FAILED"));

        // … et pendant 2 s, aucune notification PAYMENT_RECEIVED n'apparaît.
        // ⚠️ during() : on vérifie une ABSENCE dans la durée, pas à un instant précis,
        //    sinon le test passerait même si la notification arrivait 100 ms plus tard.
        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(3)).untilAsserted(() ->
                assertThat(notificationTypesFor(renterId)).doesNotContain("PAYMENT_RECEIVED"));
    }

    @Test
    @DisplayName("PATCH /cancel → CANCELLED + notification d'annulation, aucun paiement")
    void should_cancel_booking_and_notify_renter() {
        // Given
        UUID bookingId = createBooking(UUID.randomUUID()).getBody().id();

        // When
        ResponseEntity<BookingResponse> response = restTemplate.exchange(
                "/api/bookings/" + bookingId + "/cancel", HttpMethod.PATCH, null, BookingResponse.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().status()).isEqualTo(BookingStatus.CANCELLED);

        await().atMost(ASYNC_TIMEOUT).untilAsserted(() ->
                assertThat(notificationTypesFor(renterId))
                        .containsExactlyInAnyOrder("BOOKING_CREATED", "BOOKING_CANCELLED"));

        // Une réservation annulée n'est jamais payée
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payments WHERE booking_id = ?", Long.class, bookingId))
                .isZero();
    }

    @Test
    @DisplayName("Même clientRequestId envoyé 2 fois → une seule réservation (idempotence)")
    void should_return_same_booking_when_request_is_replayed() {
        UUID clientRequestId = UUID.randomUUID();

        BookingResponse first = createBooking(clientRequestId).getBody();
        BookingResponse second = createBooking(clientRequestId).getBody();

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE vehicle_id = ?", Long.class, vehicleId))
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("Deuxième réservation sur un créneau déjà pris → 409 Conflict")
    void should_reject_overlapping_booking_with_409() {
        // Given : une réservation PENDING sur [start, end)
        createBooking(UUID.randomUUID());

        // When : un autre client réserve un créneau qui chevauche
        CreateBookingRequest overlapping = new CreateBookingRequest(
                vehicleId, renterId, start.plusDays(1), end.plusDays(1), UUID.randomUUID());
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/bookings", overlapping, String.class);

        // Then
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
    // Helpers
    // ================================================================

    private ResponseEntity<BookingResponse> createBooking(UUID clientRequestId) {
        CreateBookingRequest request = new CreateBookingRequest(
                vehicleId, renterId, start, end, clientRequestId);
        return restTemplate.postForEntity("/api/bookings", request, BookingResponse.class);
    }

    private List<String> notificationTypesFor(UUID recipientId) {
        return jdbcTemplate.queryForList(
                "SELECT type FROM notifications WHERE recipient_id = ?", String.class, recipientId);
    }
}
