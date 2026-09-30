package com.carrental.platform.booking.domain.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modèle métier : une réservation de véhicule.
 * ⚠️ Aucune annotation technique. Java pur.
 */
public record Booking(
        UUID id,
        UUID vehicleId,
        UUID renterId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalPrice,      //  BigDecimal pour l'argent
        BookingStatus status,
        UUID clientRequestId        // ← pour l'idempotence
) {

    // ================================================================
    // Méthodes métier
    // ================================================================

    /**
     * Les dates sont-elles cohérentes ?
     */
    public boolean hasValidDates() {
        return startDate != null
                && endDate != null
                && endDate.isAfter(startDate);
    }

    /**
     * La réservation commence-t-elle dans le futur ?
     * (on ne peut pas réserver dans le passé)
     */
    public boolean isInFuture() {
        return startDate != null && startDate.isAfter(LocalDateTime.now());
    }

    /**
     * Nombre de jours de location (arrondi au supérieur).
     * Une réservation du 14 à 10h au 16 à 14h = 3 jours.
     */
    public long getDurationInDays() {
        if (!hasValidDates()) {
            return 0;
        }
        long hours = Duration.between(startDate, endDate).toHours();
        return (hours + 23) / 24;   // arrondi vers le haut
    }

    /**
     * La réservation peut-elle être annulée ?
     */
    public boolean isCancellable() {
        return (this.status == BookingStatus.PENDING || this.status == BookingStatus.CONFIRMED)
                && this.startDate.isAfter(LocalDateTime.now());
    }

    /**
     * La réservation est-elle en cours ?
     */
    public boolean isInProgress() {
        LocalDateTime now = LocalDateTime.now();
        return this.status == BookingStatus.CONFIRMED
                && now.isAfter(this.startDate)
                && now.isBefore(this.endDate);
    }

    /**
     * La réservation est-elle terminée ?
     */
    public boolean isCompleted() {
        return this.status == BookingStatus.COMPLETED
                || (this.status == BookingStatus.CONFIRMED && LocalDateTime.now().isAfter(this.endDate));
    }

    /**
     * Chevauche-t-elle une autre réservation ?
     * Règle : [startA, endA) ∩ [startB, endB) ≠ ∅
     */
    public boolean overlapsWith(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return this.startDate.isBefore(otherEnd) && this.endDate.isAfter(otherStart);
    }

    // ================================================================
    // Méthodes "avec..." (records immuables)
    // ================================================================

    public Booking withStatus(BookingStatus newStatus) {
        return new Booking(id, vehicleId, renterId, startDate, endDate,
                totalPrice, newStatus, clientRequestId);
    }

    /**
     * La réservation peut-elle être confirmée ?
     * Uniquement si elle est PENDING.
     */
    public boolean isConfirmable() {
        return this.status == BookingStatus.PENDING
                && this.startDate.isAfter(LocalDateTime.now());
    }

    /**
     * La réservation est-elle dans un état qui permet le paiement ?
     * Seules les réservations CONFIRMED doivent être payées.
     */
    public boolean isPayable() {
        return this.status == BookingStatus.CONFIRMED;
    }
}