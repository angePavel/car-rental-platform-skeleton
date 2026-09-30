package com.carrental.platform.payment.adapter.in.event;

import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.payment.application.port.in.ProcessPaymentCommand;
import com.carrental.platform.payment.application.port.in.ProcessPaymentUseCase;
import com.carrental.platform.payment.domain.model.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Adapter d'entrée : écoute BookingConfirmedEvent et déclenche
 * automatiquement le paiement.
 * ⚠️ C'est un pattern de "réaction en chaîne" :
 *   1. Le propriétaire appelle PATCH /bookings/{id}/confirm
 *   2. BookingService publie BookingConfirmedEvent
 *   3. CE LISTENER réagit et déclenche un paiement
 *   4. Si le paiement réussit, PaymentSucceededEvent est publié
 *   5. (Plus tard) Un listener dans booking écoutera et pourra changer
 *      le statut de la réservation en "PAID"
 *
 * Aucun humain n'appelle l'endpoint de paiement. Tout est réactif.
 */
@Component
public class BookingConfirmedPaymentListener {

    private static final Logger log = LoggerFactory.getLogger(BookingConfirmedPaymentListener.class);

    private final ProcessPaymentUseCase processPaymentUseCase;

    public BookingConfirmedPaymentListener(ProcessPaymentUseCase processPaymentUseCase) {
        this.processPaymentUseCase = processPaymentUseCase;
    }

    @ApplicationModuleListener
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        log.info("💰 BookingConfirmedEvent reçu → déclenchement du paiement pour bookingId={}",
                event.bookingId());

        try {
            ProcessPaymentCommand command = new ProcessPaymentCommand(
                    event.bookingId(),// amount : sera récupéré via BookingLookupPort
                    "EUR"             // devise par défaut
            );

            Payment payment = processPaymentUseCase.processPayment(command);

            log.info("💰 Résultat du paiement pour bookingId={} : status={}",
                    event.bookingId(), payment.status());

        } catch (Exception e) {
            // ⚠️ On catche pour éviter de casser la chaîne d'événements.
            // En cas d'échec persistant, l'event sera retryé par Spring Modulith.
            log.error("💥 Erreur lors du paiement pour bookingId={} : {}",
                    event.bookingId(), e.getMessage(), e);
            throw e;   // ← important : on relance pour que Spring Modulith retry
        }
    }
}