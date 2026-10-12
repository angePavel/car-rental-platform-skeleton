package com.carrental.platform.booking.application.service.fake;

import com.carrental.platform.booking.application.port.out.BookingPaymentPort;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Faux port de paiement de booking : enregistre les demandes pour les assertions.
 */
public class FakeBookingPayment implements BookingPaymentPort {

    private final List<PaymentRequest> requests = new ArrayList<>();
    private final List<UUID> captures = new ArrayList<>();
    private final List<UUID> cancellations = new ArrayList<>();
    private final Map<UUID, BigDecimal> refunds = new HashMap<>();
    private boolean captureSucceeds = true;

    @Override
    public PaymentLink requestPayment(PaymentRequest request) {
        requests.add(request);
        return new PaymentLink(URI.create("https://pay.test/" + request.bookingId()), request.deadline());
    }

    @Override
    public boolean capture(UUID bookingId) {
        captures.add(bookingId);
        return captureSucceeds;
    }

    @Override
    public void cancel(UUID bookingId) {
        cancellations.add(bookingId);
    }

    @Override
    public void refund(UUID bookingId, BigDecimal amount) {
        refunds.put(bookingId, amount);
    }

    /** Les prochains débits échoueront (empreinte expirée…). */
    public void failCaptures() {
        captureSucceeds = false;
    }

    public List<PaymentRequest> requests() { return List.copyOf(requests); }
    public List<UUID> captures() { return List.copyOf(captures); }
    public List<UUID> cancellations() { return List.copyOf(cancellations); }
    public Map<UUID, BigDecimal> refunds() { return Map.copyOf(refunds); }
}
