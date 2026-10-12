/**
 * Module BOOKING — gestion des réservations de véhicules.
 *
 * Dépendances autorisées :
 *   - shared  : utilitaires transverses
 *   - user    : pour vérifier le locataire (KYC, rôle)
 *   - vehicle : pour vérifier la disponibilité et le prix
 *   - payment : pour ouvrir / débiter / annuler / rembourser le paiement (payment::api)
 *               et suivre son évolution (payment::events)
 *
 * ⚠️ booking ORCHESTRE le paiement ; payment ne connaît pas booking (aucun cycle).
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared", "user::api", "vehicle::api", "payment::api", "payment::events" }
)
package com.carrental.platform.booking;
