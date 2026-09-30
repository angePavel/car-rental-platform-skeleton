/**
 * Module BOOKING — gestion des réservations de véhicules.
 *
 * Dépendances autorisées :
 *   - shared  : utilitaires transverses
 *   - user    : pour vérifier le locataire (KYC, rôle)
 *   - vehicle : pour vérifier la disponibilité et le prix
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared", "user::api", "vehicle::api" }
)
package com.carrental.platform.booking;
