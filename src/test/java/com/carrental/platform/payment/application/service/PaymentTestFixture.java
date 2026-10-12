package com.carrental.platform.payment.application.service;

import com.carrental.platform.MutableClock;
import com.carrental.platform.booking.application.service.fake.FakeEventPublisher;
import com.carrental.platform.payment.application.port.in.OpenPaymentCommand;
import com.carrental.platform.payment.application.port.in.PaymentCheckout;
import com.carrental.platform.payment.application.service.fake.FakePaymentProvider;
import com.carrental.platform.payment.application.service.fake.FakePaymentRepository;
import com.carrental.platform.payment.application.service.fake.FakeProcessedProviderEvents;
import com.carrental.platform.shared.domain.model.Money;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

/**
 * Assemble les services du module payment avec des faux adaptateurs, comme le ferait Spring.
 */
class PaymentTestFixture {

    static final Money HUNDRED_EUROS = Money.of(new BigDecimal("100.00"), "EUR");

    final MutableClock clock = MutableClock.fixed();
    final FakePaymentRepository repository = new FakePaymentRepository();
    final FakePaymentProvider provider = new FakePaymentProvider();
    final FakeEventPublisher events = new FakeEventPublisher();
    final FakeProcessedProviderEvents processedEvents = new FakeProcessedProviderEvents();

    final PaymentSynchronizer synchronizer =
            new PaymentSynchronizer(repository, provider, new PaymentEventPublisher(events));
    final PaymentCheckoutService checkout =
            new PaymentCheckoutService(repository, provider, new PaymentEventPublisher(events), clock);
    final PaymentLifecycleService lifecycle = new PaymentLifecycleService(repository, provider, synchronizer);
    final ProviderEventService providerEvents = new ProviderEventService(processedEvents, repository, synchronizer,
            events, new ReconciliationSettings(Duration.ofMinutes(10), 50), clock);

    /** Ouvre un paiement de 100 € pour une nouvelle référence. */
    UUID openPayment() {
        UUID reference = UUID.randomUUID();
        open(reference, HUNDRED_EUROS);
        return reference;
    }

    PaymentCheckout open(UUID reference, Money amount) {
        return checkout.open(new OpenPaymentCommand(reference, UUID.randomUUID(), amount, "Location test",
                clock.instant().plus(Duration.ofHours(1))));
    }

    /** Le client paie sur la page : l'empreinte est posée chez le prestataire. @return id du paiement prestataire */
    String customerPays(UUID reference) {
        return provider.customerPays(repository.getByReference(reference).providerSessionId());
    }

    /** Paiement ouvert, payé par le client, et empreinte constatée par l'application. */
    UUID authorizedPayment() {
        UUID reference = openPayment();
        String paymentId = customerPays(reference);
        synchronizer.synchronize(
                com.carrental.platform.payment.application.port.in.provider.ProviderObjectType.PAYMENT, paymentId);
        events.clear();
        return reference;
    }
}
