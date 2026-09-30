package com.carrental.platform.booking.application.service.fake;

import org.springframework.context.ApplicationEventPublisher;

import java.util.ArrayList;
import java.util.List;

/**
 * Fake du ApplicationEventPublisher pour les tests unitaires.
 *
 * Ne fait PAS de dispatch réel aux listeners. Il stocke simplement
 * les events publiés pour permettre de les inspecter dans les assertions.
 */
public class FakeEventPublisher implements ApplicationEventPublisher {

    private final List<Object> publishedEvents = new ArrayList<>();

    @Override
    public void publishEvent(Object event) {
        publishedEvents.add(event);
    }

    // ================================================================
    // Méthodes utilitaires pour les TESTS
    // ================================================================

    public List<Object> getPublishedEvents() {
        return List.copyOf(publishedEvents);
    }

    public boolean hasPublishedEventOfType(Class<?> eventClass) {
        return publishedEvents.stream().anyMatch(eventClass::isInstance);
    }

    public <T> T getLastEventOfType(Class<T> eventClass) {
        return publishedEvents.stream()
                .filter(eventClass::isInstance)
                .map(eventClass::cast)
                .reduce((first, second) -> second)   // garde le dernier
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun événement de type " + eventClass.getSimpleName() + " n'a été publié"
                ));
    }

    public void clear() {
        publishedEvents.clear();
    }
}