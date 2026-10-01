/**
 * Module PAYMENT — traitement des paiements pour les réservations.
 * Dépendances autorisées :
 *   - shared          : utilitaires transverses
 *   - booking::api    : pour lire les réservations
 *   - booking::events : pour ÉCOUTER BookingConfirmedEvent
 * ⚠️ Le module payment réagit à la confirmation d'une réservation
 * en déclenchant automatiquement un paiement.
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared", "booking::api", "booking::events" }
)
package com.carrental.platform.payment;