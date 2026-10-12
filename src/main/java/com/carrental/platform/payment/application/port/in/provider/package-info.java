/**
 * Ports d'entrée INTERNES au module payment : ce que déclenchent le prestataire de paiement
 * (webhooks) et les tâches planifiées. Ce package n'est pas dans payment::api :
 * aucun autre module ne peut l'appeler.
 */
package com.carrental.platform.payment.application.port.in.provider;
