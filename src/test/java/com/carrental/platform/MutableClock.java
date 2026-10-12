package com.carrental.platform;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Horloge de test que l'on fait avancer à la main : "48 heures plus tard" sans attendre 48 heures.
 */
public final class MutableClock extends Clock {

    private Instant instant;
    private final ZoneId zone;

    public MutableClock(Instant instant, ZoneId zone) {
        this.instant = instant;
        this.zone = zone;
    }

    /** Une date fixe et lointaine : les réservations "dans le futur" le restent quel que soit le jour du test. */
    public static MutableClock fixed() {
        return new MutableClock(Instant.parse("2030-01-10T08:00:00Z"), ZoneId.of("Europe/Paris"));
    }

    public void advance(Duration duration) {
        instant = instant.plus(duration);
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new MutableClock(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
