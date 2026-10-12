package com.carrental.platform.payment.adapter.config;

import com.carrental.platform.payment.adapter.in.webhook.StripeWebhookProperties;
import com.carrental.platform.payment.application.service.ReconciliationSettings;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration du module payment : traduit les propriétés (application.yml) en réglages
 * pour la couche application, qui ne connaît pas Spring Boot.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ReconciliationProperties.class, StripeWebhookProperties.class})
public class PaymentConfiguration {

    @Bean
    ReconciliationSettings reconciliationSettings(ReconciliationProperties properties) {
        return new ReconciliationSettings(properties.staleAfter(), properties.batchSize());
    }
}
