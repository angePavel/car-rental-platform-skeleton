/**
 * Événements publics du module payment : le contrat que les autres modules peuvent ÉCOUTER.
 *
 * ⚠️ Ces événements ne parlent que de paiements et de {@code reference} : payment ne sait pas
 * ce qu'il fait payer. C'est à l'écouteur (ex. booking) de relier la référence à son propre objet.
 */
@org.springframework.modulith.NamedInterface("events")
package com.carrental.platform.payment.domain.event;
