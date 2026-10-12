package com.carrental.platform.payment.adapter.in.event;

import com.carrental.platform.payment.application.port.in.provider.ProviderEventReceived;
import com.carrental.platform.payment.application.port.in.provider.SynchronizePaymentUseCase;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Traite en asynchrone les événements du prestataire reçus par le webhook.
 *
 * @ApplicationModuleListener : exécution après le commit de la réception, dans une
 * nouvelle transaction, et publication enregistrée par Spring Modulith : si le traitement
 * échoue (prestataire injoignable…), l'événement reste "incomplet" et peut être rejoué.
 */
@Component
public class ProviderEventListener {

    private final SynchronizePaymentUseCase synchronizePayment;

    public ProviderEventListener(SynchronizePaymentUseCase synchronizePayment) {
        this.synchronizePayment = synchronizePayment;
    }

    @ApplicationModuleListener
    public void on(ProviderEventReceived event) {
        synchronizePayment.synchronize(event.objectType(), event.objectId());
    }
}
