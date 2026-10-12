package com.carrental.platform.payment.application.port.in.provider;

public interface ReconcilePaymentsUseCase {

    /**
     * Resynchronise les paiements restés trop longtemps en attente (webhook perdu ou en retard).
     *
     * @return nombre de paiements vérifiés
     */
    int reconcileStalePayments();
}
