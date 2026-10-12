package com.carrental.platform.payment;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.booking.BookingTestData;
import com.carrental.platform.payment.application.port.in.RefundPaymentUseCase;
import com.carrental.platform.payment.application.service.fake.FakePaymentProvider;
import com.carrental.platform.shared.domain.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Deux remboursements simultanés du même paiement → un seul remboursement RÉEL.
 *
 * Trois garde-fous se complètent, selon le timing des threads :
 *   - la clé d'idempotence envoyée au prestataire ("refund:<référence>") : il ne crée qu'un remboursement ;
 *   - @Version : si les deux transactions ont lu le paiement avant que l'une ne commite,
 *     la seconde échoue au commit (ObjectOptimisticLockingFailureException) ;
 *   - la règle métier : si la seconde lit un paiement déjà remboursé, elle s'arrête sans rien faire.
 *
 * Le paiement est inséré sans aucune réservation : payment ne dépend plus de booking, même en base
 * (seul le payeur doit exister, car les notifications lui sont adressées).
 * Le test est répété car le timing varie d'une exécution à l'autre.
 */
@DisplayName("Payment - Remboursements concurrents")
class PaymentRefundConcurrencyIT extends AbstractIntegrationTest {

    private static final Money HUNDRED_EUROS = Money.of(new BigDecimal("100.00"), "EUR");

    @Autowired
    private RefundPaymentUseCase refundPaymentUseCase;

    @Autowired
    private FakePaymentProvider paymentProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @RepeatedTest(5)
    @DisplayName("2 remboursements en parallèle → un seul remboursement chez le prestataire, statut REFUNDED")
    void should_refund_only_once_when_two_refunds_race() throws Exception {
        // Given : un paiement débité (version = 0)
        UUID reference = UUID.randomUUID();
        String providerPaymentId = "pi_concurrency_" + reference;
        insertCapturedPayment(reference, providerPaymentId);
        paymentProvider.registerCapturedPayment(providerPaymentId, reference, HUNDRED_EUROS);

        // When : 2 threads lancent le remboursement au même instant
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Throwable> failures = new ArrayList<>();
        try {
            List<Future<?>> attempts = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                attempts.add(executor.submit(() -> {
                    startGate.await();   // les 2 threads démarrent ensemble
                    refundPaymentUseCase.refund(reference, HUNDRED_EUROS);
                    return null;
                }));
            }
            startGate.countDown();
            for (Future<?> attempt : attempts) {
                try {
                    attempt.get(10, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    failures.add(e.getCause());
                }
            }
        } finally {
            executor.shutdownNow();
        }

        // Then : un seul remboursement réel, quel que soit le déroulement
        assertThat(paymentProvider.refundCountFor(providerPaymentId)).isEqualTo(1);
        // … au plus un rejet, et seulement par le verrouillage optimiste
        assertThat(failures).hasSizeLessThanOrEqualTo(1)
                .allSatisfy(failure -> assertThat(failure).isInstanceOf(ObjectOptimisticLockingFailureException.class));
        // … et en base : remboursé une seule fois (une seule mise à jour : version 0 → 1)
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM payments WHERE reference_id = ?", String.class, reference))
                .isEqualTo("REFUNDED");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT version FROM payments WHERE reference_id = ?", Long.class, reference))
                .isEqualTo(1L);
    }

    private void insertCapturedPayment(UUID reference, String providerPaymentId) {
        // Payeur réel : la notification de remboursement lui est adressée (clé étrangère vers users)
        UUID payerId = new BookingTestData(jdbcTemplate).insertVerifiedUser("RENTER");
        jdbcTemplate.update("""
                INSERT INTO payments (id, reference_id, payer_id, amount, currency, status,
                                      provider_payment_id, created_at, version)
                VALUES (?, ?, ?, 100.00, 'EUR', 'CAPTURED', ?, ?, 0)
                """, UUID.randomUUID(), reference, payerId, providerPaymentId,
                Timestamp.from(Instant.now()));
    }
}
