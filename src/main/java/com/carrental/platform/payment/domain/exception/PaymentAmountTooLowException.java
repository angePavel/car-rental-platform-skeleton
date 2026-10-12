package com.carrental.platform.payment.domain.exception;

import com.carrental.platform.shared.domain.exception.DomainException;
import com.carrental.platform.shared.domain.model.Money;

/**
 * Montant inférieur au minimum accepté par le prestataire de paiement (0,50 € chez Stripe).
 * On refuse explicitement avant l'appel, plutôt que de laisser remonter une erreur du prestataire.
 */
public class PaymentAmountTooLowException extends DomainException {

    private final Money amount;
    private final Money minimum;

    public PaymentAmountTooLowException(Money amount, Money minimum) {
        super("Le montant " + amount.amount() + " " + amount.currency()
                + " est inférieur au minimum accepté (" + minimum.amount() + " " + minimum.currency() + ")");
        this.amount = amount;
        this.minimum = minimum;
    }

    public Money getAmount() { return amount; }
    public Money getMinimum() { return minimum; }
}
