package com.carrental.platform.booking.adapter.config;

import com.carrental.platform.booking.application.service.BookingDeadlines;
import com.carrental.platform.booking.domain.model.FullRefundPolicy;
import com.carrental.platform.booking.domain.model.RefundPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Câblage du module booking : c'est ICI que l'on choisit les implémentations
 * (politique de remboursement, délais), pas dans le service.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(BookingProperties.class)
public class BookingConfiguration {

    @Bean
    BookingDeadlines bookingDeadlines(BookingProperties properties) {
        return new BookingDeadlines(properties.paymentWindow(), properties.ownerConfirmationWindow());
    }

    /** Changer de politique de remboursement = changer cette seule ligne. */
    @Bean
    RefundPolicy refundPolicy() {
        return new FullRefundPolicy();
    }
}
