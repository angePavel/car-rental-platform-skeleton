package com.carrental.platform.payment.adapter.in.scheduling;

import com.carrental.platform.payment.application.port.in.provider.ReconcilePaymentsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Filet de sécurité des webhooks : un webhook peut se perdre (application arrêtée, réseau…),
 * et en mode test Stripe ne réessaie que quelques fois. Régulièrement, on relit chez le
 * prestataire les paiements restés en attente.
 */
@Component
public class PaymentReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PaymentReconciliationScheduler.class);

    private final ReconcilePaymentsUseCase reconcilePayments;

    public PaymentReconciliationScheduler(ReconcilePaymentsUseCase reconcilePayments) {
        this.reconcilePayments = reconcilePayments;
    }

    @Scheduled(fixedDelayString = "${payment.reconciliation.interval}",
            initialDelayString = "${payment.reconciliation.interval}")
    public void reconcile() {
        int checked = reconcilePayments.reconcileStalePayments();
        if (checked > 0) {
            log.info("Réconciliation des paiements : {} paiement(s) revérifié(s) chez le prestataire", checked);
        }
    }
}
