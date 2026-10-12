package com.carrental.platform.payment.application.port.in;

public interface OpenPaymentUseCase {

    /**
     * Ouvre une page de paiement avec empreinte (les fonds seront bloqués, pas débités).
     *
     * ⚠️ Idempotent : rappeler pour la même référence renvoie la même page,
     * sans créer de second paiement.
     *
     * @throws com.carrental.platform.payment.domain.exception.PaymentAmountTooLowException
     *         montant inférieur au minimum du prestataire
     * @throws com.carrental.platform.payment.domain.exception.PaymentProviderUnavailableException
     *         prestataire injoignable (le client peut réessayer)
     */
    PaymentCheckout open(OpenPaymentCommand command);
}
