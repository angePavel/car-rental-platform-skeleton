/**
 * Modèle du domaine payment, INTERNE au module.
 *
 * ⚠️ Volontairement NON exposé (pas de @NamedInterface) : les autres modules n'ont pas
 * besoin du paiement complet. Ils passent par les cas d'usage de payment::api et
 * écoutent payment::events.
 */
package com.carrental.platform.payment.domain.model;
