/**
 * Modèle du domaine user, INTERNE au module.
 *
 * ⚠️ Volontairement NON exposé aux autres modules (pas de @NamedInterface) :
 * le record User contient le hash du mot de passe, et aucun autre module
 * n'a besoin de l'utilisateur complet. Ils passent par les méthodes de
 * UserQueryUseCase qui répondent à LEUR question (canRent, canOwn…).
 * ModularityTest échoue si un autre module importe une classe de ce package.
 */
package com.carrental.platform.user.domain.model;
