/**
 * Module NOTIFICATION — envoi de notifications (email, push, sms à terme) déclenché par les
 * événements métier publiés par les autres modules (réservation confirmée, paiement reçu,
 * véhicule disponible, etc.).
 * <p>
 * Module purement réactif : ne dépend d'aucun autre module métier, écoute uniquement des
 * événements de domaine (booking::events, payment::events).
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared", "booking::events", "payment::events" }
)
package com.carrental.platform.notification;
