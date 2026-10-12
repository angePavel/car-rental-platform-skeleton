package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.shared.domain.model.Money;

import java.util.UUID;

public interface RefundPaymentUseCase {

    /**
     * Rembourse tout ou partie d'un paiement débité. Le montant est décidé par l'appelant
     * (sa politique de remboursement) : payment ne fait qu'exécuter.
     * Idempotent : un remboursement déjà demandé n'est pas renvoyé au prestataire.
     */
    void refund(UUID reference, Money amount);
}
