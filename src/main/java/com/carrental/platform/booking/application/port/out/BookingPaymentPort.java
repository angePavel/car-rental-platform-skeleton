package com.carrental.platform.booking.application.port.out;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Ce dont booking a besoin côté paiement, exprimé dans SES termes (réservation, montant).
 *
 * ⚠️ Port défini par booking (inversion de dépendance) : le service ne connaît ni le module
 * payment ni Stripe. L'adapter BookingPaymentAdapter fait le lien avec payment::api.
 */
public interface BookingPaymentPort {

    /** Ouvre la page de paiement avec empreinte. Idempotent pour une même réservation. */
    PaymentLink requestPayment(PaymentRequest request);

    /** Débite l'empreinte. @return false si le débit a échoué (empreinte expirée, refusée…) */
    boolean capture(UUID bookingId);

    /** Ferme la page de paiement ou libère l'empreinte (rien n'est débité). */
    void cancel(UUID bookingId);

    /** Rembourse un paiement débité. */
    void refund(UUID bookingId, BigDecimal amount);

    record PaymentRequest(UUID bookingId, UUID renterId, BigDecimal amount, String description, Instant deadline) {
    }

    record PaymentLink(URI url, Instant expiresAt) {
    }
}
