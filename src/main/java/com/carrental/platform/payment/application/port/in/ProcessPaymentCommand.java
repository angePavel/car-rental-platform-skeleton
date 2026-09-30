package com.carrental.platform.payment.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

public record ProcessPaymentCommand(
        UUID bookingId,
        String currency
) {}