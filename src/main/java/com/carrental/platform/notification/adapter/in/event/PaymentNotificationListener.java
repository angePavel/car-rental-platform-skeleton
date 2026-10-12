package com.carrental.platform.notification.adapter.in.event;

import com.carrental.platform.notification.application.port.in.SendNotificationUseCase;
import com.carrental.platform.notification.domain.model.NotificationChannel;
import com.carrental.platform.notification.domain.model.NotificationType;
import com.carrental.platform.payment.domain.event.PaymentAuthorizedEvent;
import com.carrental.platform.payment.domain.event.PaymentCancelledEvent;
import com.carrental.platform.payment.domain.event.PaymentCapturedEvent;
import com.carrental.platform.payment.domain.event.PaymentRefundedEvent;
import com.carrental.platform.payment.domain.event.PaymentRequestedEvent;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.Clock;

import static com.carrental.platform.notification.adapter.in.event.NotificationFormats.amount;
import static com.carrental.platform.notification.adapter.in.event.NotificationFormats.deadline;

/**
 * Adapter d'entrée : informe le payeur de chaque étape de son paiement.
 *
 * ⚠️ Une seule classe pour les événements de payment : même source, même destinataire,
 * même façon de rédiger. Elle ne connaît que payment::events et le port IN de notification,
 * jamais les classes internes de payment. Elle ne parle pas de "réservation" : payment est générique.
 */
@Component
public class PaymentNotificationListener {

    private final SendNotificationUseCase sendNotification;
    private final Clock clock;

    public PaymentNotificationListener(SendNotificationUseCase sendNotification, Clock clock) {
        this.sendNotification = sendNotification;
        this.clock = clock;
    }

    @ApplicationModuleListener
    public void onPaymentRequested(PaymentRequestedEvent event) {
        sendNotification.send(
                event.payerId(),
                "Finalisez votre paiement",
                String.format("Pour valider votre demande, réglez %s avant le %s sur cette page sécurisée : %s. "
                                + "Le montant sera seulement bloqué sur votre carte : vous ne serez débité "
                                + "qu'à la confirmation du propriétaire.",
                        amount(event.amount(), event.currency()), deadline(event.expiresAt(), clock),
                        event.checkoutUrl()),
                NotificationType.PAYMENT_REQUESTED,
                NotificationChannel.EMAIL);
    }

    @ApplicationModuleListener
    public void onPaymentAuthorized(PaymentAuthorizedEvent event) {
        sendNotification.send(
                event.payerId(),
                "Empreinte bancaire enregistrée",
                String.format("Un montant de %s est bloqué sur votre carte. Il ne sera débité qu'à la "
                                + "confirmation du propriétaire, et libéré sinon.",
                        amount(event.amount(), event.currency())),
                NotificationType.PAYMENT_AUTHORIZED,
                NotificationChannel.EMAIL);
    }

    @ApplicationModuleListener
    public void onPaymentCaptured(PaymentCapturedEvent event) {
        sendNotification.send(
                event.payerId(),
                "Paiement confirmé",
                String.format("Votre paiement de %s a bien été débité (référence %s).",
                        amount(event.amount(), event.currency()), event.reference()),
                NotificationType.PAYMENT_RECEIVED,
                NotificationChannel.EMAIL);
    }

    /**
     * Seulement si des fonds avaient été bloqués : une page de paiement fermée ou expirée
     * sans paiement n'a rien coûté au client (l'annulation de la réservation est notifiée à part).
     */
    @ApplicationModuleListener
    public void onPaymentCancelled(PaymentCancelledEvent event) {
        if (!event.reason().wasAuthorized()) {
            return;
        }
        sendNotification.send(
                event.payerId(),
                "Empreinte bancaire libérée",
                String.format("Le montant de %s bloqué sur votre carte a été libéré : rien ne vous a été débité. "
                                + "Selon votre banque, il peut apparaître encore quelques jours.",
                        amount(event.amount(), event.currency())),
                NotificationType.PAYMENT_RELEASED,
                NotificationChannel.EMAIL);
    }

    @ApplicationModuleListener
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        sendNotification.send(
                event.payerId(),
                "Remboursement effectué",
                String.format("Un remboursement de %s a été effectué sur votre carte (référence %s). "
                                + "Il apparaîtra sous 5 à 10 jours selon votre banque.",
                        amount(event.amount(), event.currency()), event.reference()),
                NotificationType.PAYMENT_REFUNDED,
                NotificationChannel.EMAIL);
    }
}
