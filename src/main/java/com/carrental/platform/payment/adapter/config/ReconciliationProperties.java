package com.carrental.platform.payment.adapter.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param interval   fréquence de la réconciliation (lue directement par le @Scheduled)
 * @param staleAfter âge à partir duquel un paiement encore en attente est revérifié
 * @param batchSize  nombre maximum de paiements revérifiés par passage
 */
@Validated
@ConfigurationProperties(prefix = "payment.reconciliation")
public record ReconciliationProperties(
        @DefaultValue("PT5M") Duration interval,
        @DefaultValue("PT10M") Duration staleAfter,
        @Positive @DefaultValue("50") int batchSize
) {
}
