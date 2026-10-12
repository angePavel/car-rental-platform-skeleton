package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.provider.ProviderEvent;
import com.carrental.platform.payment.application.port.in.provider.ProviderEventReceived;
import com.carrental.platform.payment.application.port.in.provider.ProviderObjectType;
import com.carrental.platform.payment.application.port.in.provider.ReceiveProviderEventUseCase;
import com.carrental.platform.payment.application.port.in.provider.ReconcilePaymentsUseCase;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.application.port.out.ProcessedProviderEventPort;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.EnumSet;
import java.util.List;

/**
 * Réception des événements du prestataire, et rattrapage de ceux qui se sont perdus.
 *
 * ⚠️ La réception est volontairement minimale (dédoublonnage + mise en file) pour répondre
 * vite au prestataire ; le vrai travail est fait en asynchrone par PaymentSynchronizer.
 */
@Service
public class ProviderEventService implements ReceiveProviderEventUseCase, ReconcilePaymentsUseCase {

    private static final Logger log = LoggerFactory.getLogger(ProviderEventService.class);

    private final ProcessedProviderEventPort processedEvents;
    private final PaymentRepositoryPort repository;
    private final PaymentSynchronizer synchronizer;
    private final ApplicationEventPublisher publisher;
    private final ReconciliationSettings settings;
    private final Clock clock;

    public ProviderEventService(ProcessedProviderEventPort processedEvents,
                                PaymentRepositoryPort repository,
                                PaymentSynchronizer synchronizer,
                                ApplicationEventPublisher publisher,
                                ReconciliationSettings settings,
                                Clock clock) {
        this.processedEvents = processedEvents;
        this.repository = repository;
        this.synchronizer = synchronizer;
        this.publisher = publisher;
        this.settings = settings;
        this.clock = clock;
    }

    @Override
    @Transactional
    public boolean receive(ProviderEvent event) {
        if (!processedEvents.markAsProcessed(event.eventId())) {
            log.debug("Événement prestataire déjà reçu, ignoré : {}", event.eventId());
            return false;
        }
        // Publié dans la même transaction que le marquage : soit les deux, soit aucun.
        // Le registre Spring Modulith le rejoue si son traitement échoue.
        publisher.publishEvent(new ProviderEventReceived(event.objectType(), event.objectId()));
        return true;
    }

    /**
     * ⚠️ Pas de transaction ici : chaque paiement est resynchronisé dans SA transaction
     * (via le proxy de PaymentSynchronizer), pour qu'un échec n'empêche pas les autres.
     */
    @Override
    public int reconcileStalePayments() {
        List<Payment> stale = repository.findStale(
                EnumSet.of(PaymentStatus.AWAITING_AUTHORIZATION, PaymentStatus.REFUND_PENDING),
                clock.instant().minus(settings.staleAfter()),
                settings.batchSize());

        for (Payment payment : stale) {
            try {
                if (payment.status() == PaymentStatus.AWAITING_AUTHORIZATION) {
                    synchronizer.synchronize(ProviderObjectType.CHECKOUT_SESSION, payment.providerSessionId());
                } else {
                    synchronizer.synchronize(ProviderObjectType.REFUND, payment.providerRefundId());
                }
            } catch (RuntimeException e) {
                log.warn("Réconciliation impossible pour le paiement {} : {}", payment.id(), e.getMessage());
            }
        }
        return stale.size();
    }
}
