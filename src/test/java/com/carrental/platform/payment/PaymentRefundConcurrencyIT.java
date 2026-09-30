package com.carrental.platform.payment;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.booking.BookingTestData;
import com.carrental.platform.payment.application.port.in.RefundPaymentUseCase;
import com.carrental.platform.payment.domain.exception.PaymentFailedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Deux remboursements simultanés du même paiement → un seul doit réussir.
 *
 * Deux déroulements sont possibles, selon le timing des threads :
 *   - les deux transactions lisent SUCCESS avant que l'une ne commite
 *     → la seconde échoue au commit grâce à @Version (ObjectOptimisticLockingFailureException)
 *   - elles s'exécutent l'une après l'autre
 *     → la seconde lit REFUNDED et isRefundable() la rejette (PaymentFailedException)
 *
 * Dans les deux cas : exactement 1 succès et 1 échec.
 * ⚠️ Sans @Version, le premier déroulement donnerait 2 succès (double remboursement).
 * Le test est répété car le timing varie d'une exécution à l'autre.
 */
@DisplayName("Payment - Remboursements concurrents (optimistic locking)")
class PaymentRefundConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private RefundPaymentUseCase refundPaymentUseCase;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @RepeatedTest(5)
    @DisplayName("2 remboursements en parallèle → 1 succès, 1 rejet, statut REFUNDED")
    void should_refund_only_once_when_two_refunds_race() throws Exception {
        // Given : un paiement SUCCESS (version = 0) sur une réservation CONFIRMED
        UUID paymentId = insertSucceededPayment();

        // When : 2 threads lancent le remboursement au même instant
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Future<?>> attempts = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                attempts.add(executor.submit(() -> {
                    startGate.await();   // les 2 threads démarrent ensemble
                    return refundPaymentUseCase.refundPayment(paymentId);
                }));
            }
            startGate.countDown();

            // Then : exactement un succès, l'autre rejeté par l'un des 2 garde-fous
            int successes = 0;
            List<Throwable> failures = new ArrayList<>();
            for (Future<?> attempt : attempts) {
                try {
                    attempt.get(10, TimeUnit.SECONDS);
                    successes++;
                } catch (java.util.concurrent.ExecutionException e) {
                    failures.add(e.getCause());
                }
            }

            assertThat(successes).isEqualTo(1);
            assertThat(failures).singleElement()
                    .isInstanceOfAny(ObjectOptimisticLockingFailureException.class,
                            PaymentFailedException.class);
        } finally {
            executor.shutdownNow();
        }

        // Et en base : remboursé une seule fois (version 0 → 1)
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM payments WHERE id = ?", String.class, paymentId))
                .isEqualTo("REFUNDED");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT version FROM payments WHERE id = ?", Long.class, paymentId))
                .isEqualTo(1L);
    }

    private UUID insertSucceededPayment() {
        BigDecimal amount = new BigDecimal("100.00");
        UUID bookingId = new BookingTestData(jdbcTemplate).insertBooking("CONFIRMED", amount);
        UUID paymentId = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO payments (id, booking_id, amount, currency, status,
                                      transaction_id, idempotency_key, version)
                VALUES (?, ?, ?, 'EUR', 'SUCCESS', ?, ?, 0)
                """, paymentId, bookingId, amount,
                "TXN-" + paymentId.toString().substring(0, 8), "booking:" + bookingId);
        return paymentId;
    }
}
