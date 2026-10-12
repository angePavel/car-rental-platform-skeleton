package com.carrental.platform.booking.adapter.out.external;

import com.carrental.platform.booking.application.port.out.BookingPaymentPort;
import com.carrental.platform.payment.application.port.in.CancelPaymentUseCase;
import com.carrental.platform.payment.application.port.in.CaptureOutcome;
import com.carrental.platform.payment.application.port.in.CapturePaymentUseCase;
import com.carrental.platform.payment.application.port.in.OpenPaymentCommand;
import com.carrental.platform.payment.application.port.in.OpenPaymentUseCase;
import com.carrental.platform.payment.application.port.in.PaymentCheckout;
import com.carrental.platform.payment.application.port.in.RefundPaymentUseCase;
import com.carrental.platform.shared.domain.model.Money;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Adapter inter-modules : implémente BookingPaymentPort (défini dans booking)
 * en appelant l'API publique du module payment (payment::api).
 *
 * ⚠️ SEUL endroit de booking qui connaît payment. La réservation y devient une
 * "référence" de paiement (son id), et le prix un montant en euros.
 */
@Component
public class BookingPaymentAdapter implements BookingPaymentPort {

    /** Devise unique de la plateforme. */
    private static final String PLATFORM_CURRENCY = "EUR";

    private final OpenPaymentUseCase openPayment;
    private final CapturePaymentUseCase capturePayment;
    private final CancelPaymentUseCase cancelPayment;
    private final RefundPaymentUseCase refundPayment;

    public BookingPaymentAdapter(OpenPaymentUseCase openPayment,
                                 CapturePaymentUseCase capturePayment,
                                 CancelPaymentUseCase cancelPayment,
                                 RefundPaymentUseCase refundPayment) {
        this.openPayment = openPayment;
        this.capturePayment = capturePayment;
        this.cancelPayment = cancelPayment;
        this.refundPayment = refundPayment;
    }

    @Override
    public PaymentLink requestPayment(PaymentRequest request) {
        PaymentCheckout checkout = openPayment.open(new OpenPaymentCommand(
                request.bookingId(), request.renterId(), euros(request.amount()),
                request.description(), request.deadline()));
        return new PaymentLink(checkout.checkoutUrl(), checkout.expiresAt());
    }

    @Override
    public boolean capture(UUID bookingId) {
        return capturePayment.capture(bookingId) == CaptureOutcome.CAPTURED;
    }

    @Override
    public void cancel(UUID bookingId) {
        cancelPayment.cancel(bookingId);
    }

    @Override
    public void refund(UUID bookingId, BigDecimal amount) {
        refundPayment.refund(bookingId, euros(amount));
    }

    private static Money euros(BigDecimal amount) {
        return Money.of(amount, PLATFORM_CURRENCY);
    }
}
