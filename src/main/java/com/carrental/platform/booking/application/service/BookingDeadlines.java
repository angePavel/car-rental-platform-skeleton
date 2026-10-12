package com.carrental.platform.booking.application.service;

import java.time.Duration;
import java.util.Objects;

/**
 * Délais accordés aux deux parties (fournis par la configuration, voir BookingConfiguration).
 *
 * @param paymentWindow             temps laissé au locataire pour payer (le créneau lui est tenu)
 * @param ownerConfirmationWindow   temps laissé au propriétaire pour confirmer une fois les fonds bloqués
 */
public record BookingDeadlines(Duration paymentWindow, Duration ownerConfirmationWindow) {

    public BookingDeadlines {
        Objects.requireNonNull(paymentWindow, "paymentWindow");
        Objects.requireNonNull(ownerConfirmationWindow, "ownerConfirmationWindow");
        if (paymentWindow.isNegative() || paymentWindow.isZero()
                || ownerConfirmationWindow.isNegative() || ownerConfirmationWindow.isZero()) {
            throw new IllegalArgumentException("Les délais de réservation doivent être positifs");
        }
    }
}
