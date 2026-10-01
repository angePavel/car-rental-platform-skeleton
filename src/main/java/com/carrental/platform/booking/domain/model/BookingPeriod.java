package com.carrental.platform.booking.domain.model;

import com.carrental.platform.booking.domain.exception.InvalidBookingDatesException;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Value Object : la période d'une réservation, intervalle semi-ouvert [start, end).
 *
 * ⚠️ "Always valid" : la validation est faite dans le constructeur.
 * Une BookingPeriod invalide (dates manquantes, fin avant début) ne peut pas exister,
 * donc le code qui en reçoit une n'a plus jamais à revérifier les dates.
 *
 * Toutes les règles de calcul sur les dates vivent ici (durée facturée, chevauchement) :
 * une seule implémentation, testable sans Spring ni base de données.
 */
public record BookingPeriod(LocalDateTime start, LocalDateTime end) {

    public BookingPeriod {
        if (start == null || end == null) {
            throw new InvalidBookingDatesException("Les dates sont obligatoires");
        }
        if (!end.isAfter(start)) {
            throw new InvalidBookingDatesException(
                    "La date de fin doit être strictement après la date de début");
        }
    }

    /**
     * Nombre de jours facturés (arrondi au jour supérieur, sur les heures entières).
     * 24h → 1 jour, 24h30 → 1 jour, 25h → 2 jours, 49h → 3 jours.
     * ⚠️ Les minutes au-delà de la dernière heure entière ne sont pas comptées.
     */
    public long billableDays() {
        long hours = Duration.between(start, end).toHours();
        return (hours + 23) / 24;   // arrondi vers le haut
    }

    /**
     * Chevauchement de deux intervalles [start, end) :
     * deux réservations "bout à bout" (l'une finit quand l'autre commence) ne se chevauchent pas.
     * ⚠️ Même règle que la contrainte PostgreSQL no_overlapping_bookings (tsrange '[)').
     */
    public boolean overlaps(BookingPeriod other) {
        return start.isBefore(other.end) && end.isAfter(other.start);
    }

    public boolean startsBefore(LocalDateTime instant) {
        return start.isBefore(instant);
    }
}
