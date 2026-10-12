package com.carrental.platform.shared.adapter.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active les tâches planifiées (@Scheduled) : échéances de réservation, réconciliation des paiements.
 *
 * Un seul interrupteur : app.scheduling.enabled=false les coupe toutes. Les tests d'intégration
 * le font, pour déclencher ces traitements eux-mêmes au moment voulu.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
@EnableScheduling
public class SchedulingConfiguration {
}
