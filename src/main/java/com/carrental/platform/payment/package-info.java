/**
 * Module PAYMENT — paiements avec empreinte bancaire (autorisation puis débit), via Stripe.
 *
 * ⚠️ Module GÉNÉRIQUE : il ne connaît pas les réservations. Il paie une "référence"
 * opaque fournie par l'appelant, ce qui le rend réutilisable (cautions, frais…).
 * Il ne dépend d'aucun module métier :
 *   - les autres modules l'APPELLENT via payment::api (ouvrir, débiter, annuler, rembourser) ;
 *   - ils ÉCOUTENT payment::events pour réagir (empreinte posée, débit, remboursement…).
 *
 * Dépendances autorisées :
 *   - shared : utilitaires transverses (Money, pagination, exceptions)
 */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = { "shared" }
)
package com.carrental.platform.payment;
