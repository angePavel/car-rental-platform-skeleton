package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.shared.domain.model.Money;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Demande d'ouverture d'un paiement avec empreinte.
 *
 * @param reference   identifiant de ce qui est payé (opaque pour payment, ex. id de réservation)
 * @param payerId     qui paie (destinataire des notifications de paiement)
 * @param description libellé affiché au client sur la page de paiement
 * @param expiresAt   au-delà, la page de paiement expire et le paiement est annulé
 */
public record OpenPaymentCommand(UUID reference, UUID payerId, Money amount, String description, Instant expiresAt) {

    public OpenPaymentCommand {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(payerId, "payerId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }
}
