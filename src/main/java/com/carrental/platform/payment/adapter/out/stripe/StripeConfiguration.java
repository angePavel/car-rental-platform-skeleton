package com.carrental.platform.payment.adapter.out.stripe;

import com.carrental.platform.payment.application.port.out.PaymentProviderPort;
import com.stripe.StripeClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Branche Stripe comme prestataire de paiement (par défaut).
 *
 * Les tests d'intégration positionnent payment.provider=fake et fournissent leur propre
 * PaymentProviderPort : aucune clé Stripe ni aucun appel réseau n'est alors nécessaire.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "payment.provider", havingValue = "stripe", matchIfMissing = true)
@EnableConfigurationProperties(StripeApiProperties.class)
public class StripeConfiguration {

    /**
     * Client instancié (et non la clé statique globale Stripe.apiKey, bientôt dépréciée) :
     * pas d'état global, et un client par configuration si besoin.
     */
    @Bean
    StripeClient stripeClient(StripeApiProperties properties) {
        return StripeClient.builder()
                .setApiKey(properties.secretKey())
                .setMaxNetworkRetries(2)      // rejoue les erreurs réseau, en toute sécurité grâce aux clés d'idempotence
                .setConnectTimeout(5_000)
                .setReadTimeout(20_000)
                .build();
    }

    @Bean
    PaymentProviderPort stripePaymentProvider(StripeClient client, StripeApiProperties properties) {
        return new StripePaymentProvider(client, properties);
    }
}
