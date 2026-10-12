package com.carrental.platform.booking.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Combien rembourser quand une réservation débitée est annulée.
 *
 * ⚠️ Principe ouvert/fermé : changer la politique (barème selon le délai, frais…) = écrire
 * une nouvelle implémentation et la déclarer dans BookingConfiguration. Le service, lui, ne change pas.
 */
public interface RefundPolicy {

    BigDecimal refundableAmount(Booking booking, LocalDateTime cancelledAt);
}
