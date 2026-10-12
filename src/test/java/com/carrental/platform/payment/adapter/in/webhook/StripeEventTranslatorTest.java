package com.carrental.platform.payment.adapter.in.webhook;

import com.carrental.platform.payment.application.port.in.provider.ProviderEvent;
import com.carrental.platform.payment.application.port.in.provider.ProviderObjectType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("StripeEventTranslator")
class StripeEventTranslatorTest {

    private final StripeEventTranslator translator = new StripeEventTranslator();

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "checkout.session.completed,               CHECKOUT_SESSION",
            "checkout.session.expired,                 CHECKOUT_SESSION",
            "payment_intent.amount_capturable_updated, PAYMENT",
            "payment_intent.succeeded,                 PAYMENT",
            "payment_intent.canceled,                  PAYMENT",
            "refund.updated,                           REFUND",
            "refund.failed,                            REFUND"
    })
    @DisplayName("Traduit les événements utiles en type d'objet + identifiant")
    void should_translate_handled_events(String type, ProviderObjectType expected) {
        assertThat(translator.translate("evt_1", type, "{\"id\":\"obj_42\",\"object\":\"whatever\"}"))
                .contains(new ProviderEvent("evt_1", expected, "obj_42"));
    }

    @Test
    @DisplayName("Ignore les événements dont on n'a pas besoin")
    void should_ignore_other_events() {
        assertThat(translator.translate("evt_1", "customer.created", "{\"id\":\"cus_1\"}")).isEmpty();
    }

    @Test
    @DisplayName("Ignore un objet sans identifiant ou illisible")
    void should_ignore_malformed_object() {
        assertThat(translator.translate("evt_1", "refund.updated", "{\"object\":\"refund\"}")).isEmpty();
        assertThat(translator.translate("evt_1", "refund.updated", "pas du json")).isEmpty();
        assertThat(translator.translate("evt_1", "refund.updated", null)).isEmpty();
    }
}
