/**
 * Module PAYMENT — traitement des paiements pour les réservations.
 * Dépendances autorisées :
 *   - shared          : utilitaires transverses
 *   - user::api       : pour vérifier le payeur
 *   - booking::api    : pour lire les réservations
 *   - booking::events : pour ÉCOUTER BookingConfirmedEvent
 * ⚠️ Le module payment réagit à la confirmation d'une réservation
 * en déclenchant automatiquement un paiement.
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared", "user::api", "booking::api", "booking::events" }
)
package com.carrental.platform.payment;