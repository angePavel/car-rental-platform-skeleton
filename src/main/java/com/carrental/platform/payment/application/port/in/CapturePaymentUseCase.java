package com.carrental.platform.payment.application.port.in;

import java.util.UUID;

public interface CapturePaymentUseCase {

    /**
     * Débite les fonds bloqués par l'empreinte. Idempotent : un paiement déjà débité renvoie CAPTURED.
     */
    CaptureOutcome capture(UUID reference);
}
