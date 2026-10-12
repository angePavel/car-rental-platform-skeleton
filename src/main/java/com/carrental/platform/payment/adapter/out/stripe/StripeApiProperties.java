package com.carrental.platform.payment.adapter.out.stripe;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

/**
 * Configuration de l'API Stripe.
 *
 * ⚠️ La clé secrète vient UNIQUEMENT de la variable d'environnement STRIPE_SECRET_KEY
 * (voir application.yml et .env.example) : jamais dans le code ni dans Git.
 * @Validated : si elle manque, l'application refuse de démarrer avec un message clair,
 * au lieu d'échouer au premier paiement.
 *
 * @param successUrl page affichée au client après paiement
 * @param cancelUrl  page affichée si le client abandonne
 */
@Validated
@ConfigurationProperties(prefix = "payment.stripe")
public record StripeApiProperties(
        @NotBlank(message = "payment.stripe.secret-key est obligatoire : définissez la variable d'environnement STRIPE_SECRET_KEY")
        String secretKey,
        @NotNull URI successUrl,
        @NotNull URI cancelUrl
) {

    /** ⚠️ Ne jamais afficher la clé (logs, actuator, messages d'erreur). */
    @Override
    public String toString() {
        return "StripeApiProperties[secretKey=***, successUrl=" + successUrl + ", cancelUrl=" + cancelUrl + "]";
    }
}
