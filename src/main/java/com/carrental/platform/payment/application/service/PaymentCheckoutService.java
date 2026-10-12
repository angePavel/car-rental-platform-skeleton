package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.OpenPaymentCommand;
import com.carrental.platform.payment.application.port.in.OpenPaymentUseCase;
import com.carrental.platform.payment.application.port.in.PaymentCheckout;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.CheckoutRequest;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort.ProviderCheckout;
import com.carrental.platform.payment.application.port.out.PaymentProviderPort;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.exception.PaymentAmountTooLowException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.model.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

/**
 * Ouverture d'un paiement : crée la page de paiement chez le prestataire.
 */
@Service
public class PaymentCheckoutService implements OpenPaymentUseCase {

    private final PaymentRepositoryPort repository;
    private final PaymentProviderPort provider;
    private final PaymentEventPublisher events;
    private final Clock clock;

    public PaymentCheckoutService(PaymentRepositoryPort repository,
                                  PaymentProviderPort provider,
                                  PaymentEventPublisher events,
                                  Clock clock) {
        this.repository = repository;
        this.provider = provider;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PaymentCheckout open(OpenPaymentCommand command) {
        // 1. IDEMPOTENCE : un seul paiement par référence (requête rejouée → même page)
        Optional<Payment> existing = repository.findByReference(command.reference());
        if (existing.isPresent()) {
            return toCheckout(existing.get());
        }

        // 2. Contrainte du prestataire vérifiée AVANT l'appel, pour un message clair
        Money minimum = provider.minimumAmount(command.amount().currency());
        if (command.amount().isLessThan(minimum)) {
            throw new PaymentAmountTooLowException(command.amount(), minimum);
        }

        // 3. Création de la page chez le prestataire. La clé d'idempotence garantit qu'un
        //    rejeu (timeout, transaction annulée puis rejouée) renvoie la MÊME page.
        ProviderCheckout checkout = provider.createCheckout(new CheckoutRequest(
                command.reference(), command.amount(), command.description(), command.expiresAt(),
                "open:" + command.reference()));

        // 4. Persistance + événement (le payeur sera notifié avec le lien)
        Payment saved = repository.save(Payment.awaitingAuthorization(
                command.reference(), command.payerId(), command.amount(),
                checkout.sessionId(), checkout.url(), checkout.expiresAt(), clock.instant()));
        events.publishFor(saved);

        return toCheckout(saved);
    }

    private static PaymentCheckout toCheckout(Payment payment) {
        return new PaymentCheckout(payment.id(), payment.checkoutUrl(), payment.expiresAt());
    }
}
