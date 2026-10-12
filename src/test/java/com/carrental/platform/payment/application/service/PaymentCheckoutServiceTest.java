package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.PaymentCheckout;
import com.carrental.platform.payment.domain.event.PaymentRequestedEvent;
import com.carrental.platform.payment.domain.exception.PaymentAmountTooLowException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import com.carrental.platform.shared.domain.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PaymentCheckoutService - OpenPaymentUseCase")
class PaymentCheckoutServiceTest {

    private final PaymentTestFixture fixture = new PaymentTestFixture();

    @Test
    @DisplayName("Ouvre une page de paiement et publie PaymentRequestedEvent avec le lien")
    void should_open_checkout_and_request_payment() {
        UUID reference = UUID.randomUUID();

        PaymentCheckout checkout = fixture.open(reference, PaymentTestFixture.HUNDRED_EUROS);

        Payment payment = fixture.repository.getByReference(reference);
        assertThat(payment.status()).isEqualTo(PaymentStatus.AWAITING_AUTHORIZATION);
        assertThat(payment.checkoutUrl()).isEqualTo(checkout.checkoutUrl());
        assertThat(payment.createdAt()).isEqualTo(fixture.clock.instant());

        PaymentRequestedEvent event = fixture.events.getLastEventOfType(PaymentRequestedEvent.class);
        assertThat(event.reference()).isEqualTo(reference);
        assertThat(event.checkoutUrl()).isEqualTo(checkout.checkoutUrl());
        assertThat(event.amount()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("Idempotent : rouvrir la même référence renvoie la même page, sans second paiement")
    void should_return_same_checkout_for_same_reference() {
        UUID reference = UUID.randomUUID();

        PaymentCheckout first = fixture.open(reference, PaymentTestFixture.HUNDRED_EUROS);
        PaymentCheckout second = fixture.open(reference, PaymentTestFixture.HUNDRED_EUROS);

        assertThat(second).isEqualTo(first);
        assertThat(fixture.repository.findAll()).hasSize(1);
        assertThat(fixture.events.getPublishedEvents()).hasSize(1);
    }

    @Test
    @DisplayName("Refuse un montant sous le minimum du prestataire, sans l'appeler")
    void should_reject_amount_below_provider_minimum() {
        UUID reference = UUID.randomUUID();
        Money tooLow = Money.of(new BigDecimal("0.49"), "EUR");

        assertThatThrownBy(() -> fixture.open(reference, tooLow))
                .isInstanceOf(PaymentAmountTooLowException.class);
        assertThat(fixture.provider.sessionIdFor(reference)).isEmpty();
        assertThat(fixture.repository.findAll()).isEmpty();
    }
}
