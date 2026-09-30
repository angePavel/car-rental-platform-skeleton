/**
 * Module SHARED KERNEL.
 * <p>
 * Contient les briques transverses (types de domaine génériques, exceptions métier de base,
 * infrastructure d'événements) réutilisables par tous les autres modules applicatifs.
 * <p>
 * Déclaré en type {@code OPEN} : contrairement aux autres modules dont seul le package racine
 * est exposé, ici TOUT le contenu (y compris les sous-packages) est visible par les autres
 * modules, sans qu'ils aient besoin d'être listés dans {@code allowedDependencies}.
 * Cela reste volontairement minimal pour ne pas devenir une "boîte à tout".
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {},
        type = ApplicationModule.Type.OPEN)
package com.carrental.platform.shared;

import org.springframework.modulith.ApplicationModule;