package com.carrental.platform.booking.domain.model;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Objects;
import java.util.UUID;

/**
 * Modèle métier : une réservation de véhicule.
 * ⚠️ Aucune annotation technique. Java pur.
 *
 * Cycle de vie :
 * <pre>
 * AWAITING_PAYMENT ──(empreinte posée)──▶ PENDING ──(propriétaire confirme)──▶ CONFIRMED
 *        │                                   │                                   │
 *        └──────────────── annulation (client, échéance dépassée, paiement…) ───┴──▶ CANCELLED
 * </pre>
 *
 * ⚠️ Les règles qui dépendent de l'heure reçoivent un {@link Clock} : jamais LocalDateTime.now()
 * en dur, sinon impossible de tester "l'échéance est dépassée" sans attendre.
 *
 * @param paymentDeadline      le locataire doit avoir payé avant (statut AWAITING_PAYMENT)
 * @param confirmationDeadline le propriétaire doit avoir confirmé avant (statut PENDING)
 */
public record Booking(
        UUID id,
        UUID vehicleId,
        UUID renterId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalPrice,      //  BigDecimal pour l'argent
        BookingStatus status,
        UUID clientRequestId,       // ← pour l'idempotence
        Instant paymentDeadline,
        Instant confirmationDeadline
) {

    private static final EnumSet<BookingStatus> CANCELLABLE_STATUSES =
            EnumSet.of(BookingStatus.AWAITING_PAYMENT, BookingStatus.PENDING, BookingStatus.CONFIRMED);

    /**
     * Nouvelle réservation : le créneau est tenu pour le locataire jusqu'à {@code paymentDeadline}.
     */
    public static Booking awaitingPayment(UUID vehicleId, UUID renterId, BookingPeriod period,
                                          BigDecimal totalPrice, UUID clientRequestId, Instant paymentDeadline) {
        return new Booking(null, vehicleId, renterId, period.start(), period.end(), totalPrice,
                BookingStatus.AWAITING_PAYMENT, clientRequestId, paymentDeadline, null);
    }

    // ================================================================
    // Méthodes métier
    // ================================================================

    /**
     * La période de la réservation (Value Object qui porte les règles sur les dates).
     */
    public BookingPeriod period() {
        return new BookingPeriod(startDate, endDate);
    }

    /**
     * Nombre de jours de location (arrondi au supérieur).
     * Une réservation du 14 à 10h au 16 à 14h = 3 jours.
     */
    public long getDurationInDays() {
        return period().billableDays();
    }

    /**
     * Chevauche-t-elle une autre réservation ?
     * Règle : [startA, endA) ∩ [startB, endB) ≠ ∅
     */
    public boolean overlapsWith(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return period().overlaps(new BookingPeriod(otherStart, otherEnd));
    }

    /**
     * La réservation peut-elle être annulée ? Avant son début, tant qu'elle est active.
     */
    public boolean isCancellable(Clock clock) {
        return CANCELLABLE_STATUSES.contains(status) && startDate.isAfter(LocalDateTime.now(clock));
    }

    /**
     * Le propriétaire peut-il confirmer ? Fonds bloqués (PENDING), avant l'échéance et avant le début.
     */
    public boolean isConfirmable(Clock clock) {
        return status == BookingStatus.PENDING
                && startDate.isAfter(LocalDateTime.now(clock))
                && (confirmationDeadline == null || clock.instant().isBefore(confirmationDeadline));
    }

    /**
     * Le propriétaire a-t-il laissé passer l'échéance de confirmation ?
     */
    public boolean isConfirmationOverdue(Clock clock) {
        return status == BookingStatus.PENDING
                && confirmationDeadline != null
                && !clock.instant().isBefore(confirmationDeadline);
    }

    /**
     * La demande avait-elle été soumise au propriétaire ? (fonds bloqués, voire débités)
     * Sert à savoir s'il faut le prévenir d'une annulation.
     */
    public boolean wasSubmittedToOwner() {
        return status == BookingStatus.PENDING || status == BookingStatus.CONFIRMED;
    }

    // ================================================================
    // Transitions (records immuables : chaque transition renvoie une nouvelle instance)
    // ================================================================

    /**
     * Empreinte posée : la demande part chez le propriétaire, qui a jusqu'à {@code deadline} pour confirmer.
     */
    public Booking paymentAuthorized(Instant deadline) {
        Objects.requireNonNull(deadline, "deadline");
        return new Booking(id, vehicleId, renterId, startDate, endDate, totalPrice,
                BookingStatus.PENDING, clientRequestId, paymentDeadline, deadline);
    }

    public Booking withStatus(BookingStatus newStatus) {
        return new Booking(id, vehicleId, renterId, startDate, endDate, totalPrice,
                newStatus, clientRequestId, paymentDeadline, confirmationDeadline);
    }
}
