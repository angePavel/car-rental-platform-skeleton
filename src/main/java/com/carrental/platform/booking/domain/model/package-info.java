/**
 * Modèle du domaine booking, INTERNE au module.
 *
 * ⚠️ Volontairement NON exposé (pas de @NamedInterface) : aucun autre module n'a besoin
 * de la réservation complète. Ils écoutent booking::events, qui portent les données utiles.
 */
package com.carrental.platform.booking.domain.model;
