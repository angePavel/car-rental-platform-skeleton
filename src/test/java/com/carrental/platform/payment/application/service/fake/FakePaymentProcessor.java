package com.carrental.platform.payment.application.service.fake;

import com.carrental.platform.payment.application.port.out.PaymentProcessorPort;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Fake PSP pour les tests.
 * On peut configurer à l'avance le résultat à retourner.
 */
public class FakePaymentProcessor implements PaymentProcessorPort {

    private boolean nextCallSucceeds = true;
    private String nextTransactionId = "TXN-TEST-001";
    private String nextErrorMessage = "Carte refusée (fake)";

    @Override
    public ProcessingResult process(BigDecimal amount, String currency, String idempotencyKey) {
        if (nextCallSucceeds) {
            return ProcessingResult.success(nextTransactionId);
        } else {
            return ProcessingResult.failure(nextErrorMessage);
        }
    }

    // Configuration pour les tests
    public void willSucceed(String transactionId) {
        this.nextCallSucceeds = true;
        this.nextTransactionId = transactionId;
    }

    public void willFail(String reason) {
        this.nextCallSucceeds = false;
        this.nextErrorMessage = reason;
    }
}