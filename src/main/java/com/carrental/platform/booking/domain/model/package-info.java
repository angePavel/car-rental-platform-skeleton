/**
 * Modèle du domaine booking, exposé aux autres modules.
 * ⚠️ Le module payment utilise Booking::isPayable, Booking::totalPrice,
 * Booking::renterId. Ces méthodes font partie du contrat public.
 */
@org.springframework.modulith.NamedInterface("api")
package com.carrental.platform.booking.domain.model;