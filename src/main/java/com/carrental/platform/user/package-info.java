/**
 * Module USER — gestion des comptes utilisateurs (loueurs / locataires), profils,
 * vérification d'identité (KYC) et permis de conduire.
 * <p>
 * Dépendances autorisées :
 *   - shared : utilitaires transverses (DomainException, Money...)
 * <p>
 * Aucune dépendance vers un autre module métier : c'est un module "de base".
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared" }
)
package com.carrental.platform.user;
