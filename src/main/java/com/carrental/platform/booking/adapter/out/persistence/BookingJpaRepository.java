package com.carrental.platform.booking.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingJpaRepository extends JpaRepository<BookingEntity, UUID> {

    Optional<BookingEntity> findByClientRequestId(UUID clientRequestId);

    boolean existsByClientRequestId(UUID clientRequestId);

    List<BookingEntity> findByRenterId(UUID renterId);

    List<BookingEntity> findByVehicleId(UUID vehicleId);

    /**
     * Chevauchement de dates.
     *
     * JPQL : on cherche une réservation ACTIVE dont la plage chevauche
     * [startDate, endDate).
     *
     * Chevauchement ⟺ (existing.start < newEnd) AND (existing.end > newStart)
     *
     * Seules les réservations actives comptent (en attente de paiement, en attente du
     * propriétaire, confirmées) : celles CANCELLED ou COMPLETED ne bloquent pas le créneau.
     * ⚠️ Mêmes statuts que la contrainte PostgreSQL no_overlapping_bookings (V5).
     */
    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
        FROM BookingEntity b
        WHERE b.vehicleId = :vehicleId
          AND b.status IN ('AWAITING_PAYMENT', 'PENDING', 'CONFIRMED')
          AND b.startDate < :endDate
          AND b.endDate > :startDate
        """)
    boolean existsOverlappingBooking(
            @Param("vehicleId") UUID vehicleId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    /**
     * Réservations en attente du propriétaire dont l'échéance de confirmation est passée.
     */
    @Query("""
        SELECT b.id FROM BookingEntity b
        WHERE b.status = com.carrental.platform.booking.domain.model.BookingStatus.PENDING
          AND b.confirmationDeadline <= :now
        ORDER BY b.confirmationDeadline
        """)
    List<UUID> findIdsAwaitingConfirmationBefore(@Param("now") Instant now);
}
