/**
 * Modèle du domaine user, exposé aux autres modules.
 *
 * ⚠️ Le module vehicle utilise User::canOwn. Si on change la signature
 * de cette méthode, on casse vehicle.
 */
@org.springframework.modulith.NamedInterface("api")
package com.carrental.platform.user.domain.model;