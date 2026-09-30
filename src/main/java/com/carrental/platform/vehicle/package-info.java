/**
 * Module VEHICLE — cycle de vie des véhicules mis en location par les propriétaires
 * (annonce, disponibilité, tarification, documents administratifs du véhicule).
 * <p>
 * Dépend du module USER pour connaître le propriétaire d'un véhicule (référence par id
 * uniquement, jamais l'agrégat User complet).
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {"user", "shared", "user :: api"}
)
package com.carrental.platform.vehicle;
