/**
 * API publique du module payment (payment::api) : ce que les autres modules peuvent APPELER.
 *
 * ⚠️ Un port par cas d'usage (principe de ségrégation des interfaces) : un module qui
 * n'a besoin que de débiter ne dépend pas des méthodes de remboursement.
 * Les types échangés sont neutres (UUID, Money, URI, Instant) : rien de Stripe.
 */
@org.springframework.modulith.NamedInterface("api")
package com.carrental.platform.payment.application.port.in;
