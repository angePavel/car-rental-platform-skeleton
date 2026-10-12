package com.carrental.platform;

import com.carrental.platform.payment.application.service.fake.FakePaymentProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Remplace Stripe par le faux prestataire dans les tests d'intégration
 * (avec payment.provider=fake, la configuration Stripe n'est pas chargée).
 */
@TestConfiguration(proxyBeanMethods = false)
public class FakePaymentProviderConfiguration {

    @Bean
    FakePaymentProvider fakePaymentProvider() {
        return new FakePaymentProvider();
    }
}
