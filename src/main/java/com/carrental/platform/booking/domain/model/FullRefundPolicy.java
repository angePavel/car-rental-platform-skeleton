package com.carrental.platform.booking.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Politique actuelle : remboursement intégral, quel que soit le délai.
 */
public class FullRefundPolicy implements RefundPolicy {

    @Override
    public BigDecimal refundableAmount(Booking booking, LocalDateTime cancelledAt) {
        return booking.totalPrice();
    }
}
