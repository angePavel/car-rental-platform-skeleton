/**
 * API PUBLIQUE du module user.

 * Tous les types de ce package sont exposés aux autres modules
 * (booking, vehicle, notification...).
 *  Toute méthode ajoutée à une interface de ce package devient
 * un CONTRAT PUBLIC. La modifier = risque de casser les autres modules.
 */
@org.springframework.modulith.NamedInterface("api")
package com.carrental.platform.user.application.port.in;