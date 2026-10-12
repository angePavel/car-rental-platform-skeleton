package com.carrental.platform.booking.adapter.config;

import jakarta.validation.constraints.AssertTrue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param paymentWindow           temps laissé au locataire pour payer
 * @param ownerConfirmationWindow temps laissé au propriétaire pour confirmer une fois les fonds bloqués
 * @param deadlineCheckInterval   fréquence de vérification des échéances (lue par le @Scheduled)
 */
@Validated
@ConfigurationProperties(prefix = "booking")
public record BookingProperties(
        @DefaultValue("PT1H") Duration paymentWindow,
        @DefaultValue("PT48H") Duration ownerConfirmationWindow,
        @DefaultValue("PT1M") Duration deadlineCheckInterval
) {

    /** Stripe n'accepte qu'une durée de page de paiement entre 30 minutes et 24 heures. */
    @AssertTrue(message = "booking.payment-window doit être comprise entre 30 minutes et 24 heures")
    public boolean isPaymentWindowSupported() {
        return paymentWindow.compareTo(Duration.ofMinutes(30)) >= 0 && paymentWindow.compareTo(Duration.ofHours(24)) <= 0;
    }

    /** Une empreinte bancaire expire au bout d'environ 7 jours : le propriétaire doit confirmer avant. */
    @AssertTrue(message = "booking.owner-confirmation-window doit rester inférieure à 7 jours (durée de vie d'une empreinte)")
    public boolean isOwnerConfirmationWindowSupported() {
        return ownerConfirmationWindow.isPositive() && ownerConfirmationWindow.compareTo(Duration.ofDays(7)) < 0;
    }
}
