package com.carrental.platform.payment.adapter.out.psp;

import com.carrental.platform.payment.application.port.out.PaymentProcessorPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Adapter PSP (Payment Service Provider) SIMULÉ.
 * ⚠️ À remplacer plus tard par un StripePaymentProcessorAdapter.
 * Règles de simulation :
 *   - Montant = 666.66 → échec (pour tester les erreurs)
 *   - Autres montants → succès avec un transactionId généré
 *   - Log de chaque appel (traçabilité)
 */
@Component
public class FakePaymentProcessorAdapter implements PaymentProcessorPort {

    private static final Logger log = LoggerFactory.getLogger(FakePaymentProcessorAdapter.class);

    private static final BigDecimal FAILURE_AMOUNT = new BigDecimal("666.66");

    @Override
    public ProcessingResult process(BigDecimal amount, String currency, String idempotencyKey) {
        log.info("💳 [FAKE PSP] Traitement : amount={} {}, idempotencyKey={}",
                amount, currency, idempotencyKey);

        // Simule une règle métier : montant spécial = échec
        if (FAILURE_AMOUNT.compareTo(amount) == 0) {
            log.warn("💳 [FAKE PSP] Échec simulé pour montant {}", amount);
            return ProcessingResult.failure("Carte refusée (simulation)");
        }

        // Succès : générer un ID de transaction
        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("💳 [FAKE PSP] Succès : transactionId={}", transactionId);
        return ProcessingResult.success(transactionId);
    }
}