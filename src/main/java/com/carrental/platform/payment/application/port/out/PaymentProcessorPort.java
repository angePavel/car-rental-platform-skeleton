package com.carrental.platform.payment.application.port.out;

import java.math.BigDecimal;

/**
 * Port de sortie : interaction avec un PSP (Payment Service Provider).
 *
 * Implémenté plus tard par un StripePaymentProcessorAdapter.
 * Pour l'instant, un FakePaymentProcessorAdapter en mémoire.
 */
public interface PaymentProcessorPort {

    /**
     * Résultat d'un traitement de paiement.
     */
    record ProcessingResult(boolean success, String transactionId, String errorMessage) {
        public static ProcessingResult success(String transactionId) {
            return new ProcessingResult(true, transactionId, null);
        }
        public static ProcessingResult failure(String errorMessage) {
            return new ProcessingResult(false, null, errorMessage);
        }
    }

    /**
     * Traite un paiement auprès du PSP.
     * @param amount montant
     * @param currency devise (EUR, USD...)
     * @param idempotencyKey clé unique pour éviter les doublons
     */
    ProcessingResult process(BigDecimal amount, String currency, String idempotencyKey);
}