package com.carrental.platform.shared.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Money - Value Object")
class MoneyTest {

    @Test
    @DisplayName("Convertit en centimes pour l'euro")
    void should_convert_to_minor_units() {
        assertThat(Money.of(new BigDecimal("12.34"), "EUR").toMinorUnits()).isEqualTo(1234);
        assertThat(Money.of(new BigDecimal("100"), "EUR").toMinorUnits()).isEqualTo(10_000);
    }

    @Test
    @DisplayName("Refuse d'arrondir silencieusement un montant non représentable (12,345 €)")
    void should_refuse_amount_with_too_many_decimals() {
        assertThatThrownBy(() -> Money.of(new BigDecimal("12.345"), "EUR").toMinorUnits())
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    @DisplayName("Compare des montants de même devise, refuse des devises différentes")
    void should_compare_same_currency_only() {
        Money ten = Money.of(new BigDecimal("10.00"), "EUR");

        assertThat(ten.isLessThan(Money.of(new BigDecimal("10.01"), "EUR"))).isTrue();
        assertThat(ten.isGreaterThan(Money.of(new BigDecimal("10"), "EUR"))).isFalse();
        assertThatThrownBy(() -> ten.isLessThan(Money.of(new BigDecimal("10"), "USD")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
