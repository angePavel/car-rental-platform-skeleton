/**
 * Événements métier publiés par le module booking.
 * ⚠️ Ce package est exposé sous le nom "events" pour que d'autres
 * modules (notification, analytics...) puissent les ÉCOUTER.
 * C'est une API publique du module booking : ne pas modifier
 * la signature d'un événement sans impact analysis.
 */
@org.springframework.modulith.NamedInterface("events")
package com.carrental.platform.booking.domain.event;