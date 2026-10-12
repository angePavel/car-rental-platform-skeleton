package com.carrental.platform.payment.application.port.in;

import java.util.UUID;

public interface CancelPaymentUseCase {

    /**
     * Annule un paiement NON débité : ferme la page de paiement si le client n'a pas encore payé,
     * ou libère l'empreinte s'il a payé. Sans effet si le paiement est déjà annulé ou inexistant.
     *
     * @throws com.carrental.platform.payment.domain.exception.IllegalPaymentStateException
     *         si le paiement a déjà été débité (il faut alors le rembourser)
     */
    void cancel(UUID reference);
}
