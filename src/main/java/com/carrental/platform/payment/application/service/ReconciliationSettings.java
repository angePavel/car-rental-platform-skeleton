package com.carrental.platform.payment.application.service;

import java.time.Duration;

/**
 * Réglages de la réconciliation, fournis par la configuration (voir PaymentConfiguration).
 *
 * @param staleAfter âge à partir duquel un paiement encore en attente est revérifié chez le prestataire
 * @param batchSize  nombre maximum de paiements revérifiés par passage
 */
public record ReconciliationSettings(Duration staleAfter, int batchSize) {
}
