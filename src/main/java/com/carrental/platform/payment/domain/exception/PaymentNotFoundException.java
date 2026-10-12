package com.carrental.platform.payment.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;

import java.util.UUID;

public class PaymentNotFoundException extends DomainException {

    private final UUID identifier;

    private PaymentNotFoundException(String message, UUID identifier) {
        super(message);
        this.identifier = identifier;
    }

    public static PaymentNotFoundException byId(UUID paymentId) {
        return new PaymentNotFoundException("Aucun paiement trouvé avec l'ID : " + paymentId, paymentId);
    }

    public static PaymentNotFoundException byReference(UUID reference) {
        return new PaymentNotFoundException("Aucun paiement trouvé pour la référence : " + reference, reference);
    }

    public UUID getIdentifier() { return identifier; }
}
