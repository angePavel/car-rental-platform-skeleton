package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import com.carrental.platform.payment.domain.event.PaymentSucceededEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Adapter d'entrée : notifie le payeur quand son paiement a réussi.
 *
 * ⚠️ Dernier maillon de la réaction en chaîne déclenchée par la confirmation :
 *   1. PATCH /bookings/{id}/confirm → BookingConfirmedEvent      (module booking)
 *   2. BookingConfirmedPaymentListener → paiement → PaymentSucceededEvent (module payment)
 *   3. CE LISTENER → notification au payeur                       (module notification)
 *
 * Comme les autres listeners du module, il ne connaît que l'événement public
 * (payment::events) et le port IN de son propre module : ni PaymentService, ni Payment.
 * Grâce à @ApplicationModuleListener, il ne s'exécute qu'APRÈS le commit du paiement :
 * on ne notifie jamais un paiement qui aurait finalement été annulé (rollback).
 */
@Component
public class PaymentSucceededListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentSucceededListener.class);

    private final SendNotificationUseCase sendNotificationUseCase;

    public PaymentSucceededListener(SendNotificationUseCase sendNotificationUseCase) {
        this.sendNotificationUseCase = sendNotificationUseCase;
    }

    @ApplicationModuleListener
    public void onPaymentSucceeded(PaymentSucceededEvent event) {
        log.info("💳 PaymentSucceededEvent reçu pour bookingId={} paymentId={}",
                event.bookingId(), event.paymentId());

        sendNotificationUseCase.send(
                event.payerId(),
                "Paiement confirmé",
                String.format(
                        "Votre paiement de %s %s pour la réservation (ID: %s) a bien été reçu. "
                                + "Référence de transaction : %s.",
                        event.amount(), event.currency(), event.bookingId(), event.transactionId()
                ),
                NotificationType.PAYMENT_RECEIVED,
                NotificationChannel.EMAIL
        );
    }
}
