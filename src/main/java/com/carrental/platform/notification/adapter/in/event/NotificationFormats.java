package com.carrental.platform.notification.adapter.in.event;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * Mise en forme commune des messages de notification (montants, échéances).
 */
final class NotificationFormats {

    private static final DateTimeFormatter DEADLINE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private NotificationFormats() {
    }

    static String amount(BigDecimal amount, String currency) {
        return amount.toPlainString() + " " + currency;
    }

    /** Échéance affichée dans le fuseau de l'application. */
    static String deadline(Instant deadline, Clock clock) {
        return DEADLINE.format(deadline.atZone(clock.getZone()));
    }
}
