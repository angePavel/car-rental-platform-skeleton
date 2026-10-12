package com.carrental.platform.booking.adapter.in.event;

import com.carrental.platform.booking.application.port.in.internal.HandleBookingPaymentUseCase;
import com.carrental.platform.payment.domain.event.PaymentAuthorizedEvent;
import com.carrental.platform.payment.domain.event.PaymentCancelledEvent;
import com.carrental.platform.payment.domain.event.PaymentCapturedEvent;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Adapter d'entrée : fait avancer les réservations au rythme de leur paiement.
 *
 * La "référence" d'un paiement ouvert par booking est l'id de la réservation.
 * Un paiement d'une autre nature (référence inconnue) est simplement ignoré par le service.
 */
@Component
public class PaymentEventsListener {

    private final HandleBookingPaymentUseCase handleBookingPayment;

    public PaymentEventsListener(HandleBookingPaymentUseCase handleBookingPayment) {
        this.handleBookingPayment = handleBookingPayment;
    }

    @ApplicationModuleListener
    public void onPaymentAuthorized(PaymentAuthorizedEvent event) {
        handleBookingPayment.onPaymentAuthorized(event.reference());
    }

    @ApplicationModuleListener
    public void onPaymentCancelled(PaymentCancelledEvent event) {
        switch (event.reason()) {
            case CHECKOUT_EXPIRED -> handleBookingPayment.onCheckoutExpired(event.reference());
            case AUTHORIZATION_EXPIRED -> handleBookingPayment.onAuthorizationExpired(event.reference());
            // CHECKOUT_CANCELLED / RELEASED : annulations demandées par booking lui-même, déjà traitées
            case CHECKOUT_CANCELLED, RELEASED -> { }
        }
    }

    @ApplicationModuleListener
    public void onPaymentCaptured(PaymentCapturedEvent event) {
        handleBookingPayment.onPaymentCaptured(event.reference());
    }
}
