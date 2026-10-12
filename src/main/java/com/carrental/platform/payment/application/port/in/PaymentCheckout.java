package com.carrental.platform.payment.application.port.in;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Page de paiement à présenter au payeur.
 */
public record PaymentCheckout(UUID paymentId, URI checkoutUrl, Instant expiresAt) {
}
