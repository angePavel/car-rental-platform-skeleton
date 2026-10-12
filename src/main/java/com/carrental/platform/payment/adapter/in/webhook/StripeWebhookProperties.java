package com.carrental.platform.payment.adapter.in.webhook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param webhookSecret    secret de signature des webhooks ("whsec_…"), fourni par Stripe
 *                         (dashboard ou `stripe listen`) via la variable d'environnement STRIPE_WEBHOOK_SECRET
 * @param webhookTolerance âge maximum accepté pour un webhook : au-delà, il est rejeté
 *                         (protection contre le rejeu d'une requête interceptée)
 */
@Validated
@ConfigurationProperties(prefix = "payment.stripe")
public record StripeWebhookProperties(
        @NotBlank(message = "payment.stripe.webhook-secret est obligatoire : définissez la variable d'environnement STRIPE_WEBHOOK_SECRET")
        String webhookSecret,
        @NotNull @DefaultValue("PT5M") Duration webhookTolerance
) {

    /** ⚠️ Ne jamais afficher le secret. */
    @Override
    public String toString() {
        return "StripeWebhookProperties[webhookSecret=***, webhookTolerance=" + webhookTolerance + "]";
    }
}
