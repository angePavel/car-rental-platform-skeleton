package com.carrental.platform.booking.application.port.out;

import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de sortie : besoin du module booking vis-à-vis de la persistance.
 */

public interface BookingRepositoryPort {

    Booking save(Booking booking);

    Optional<Booking> findById(UUID id);

    Optional<Booking> findByClientRequestId(UUID clientRequestId);

    boolean existsByClientRequestId(UUID clientRequestId);

    PageResult<Booking> findAll(PageQuery query);

    List<Booking> findByRenterId(UUID renterId);

    List<Booking> findByVehicleId(UUID vehicleId);

    /**
     * Y a-t-il déjà une réservation active sur ce véhicule pour cette plage ?
     * Utilisé pour vérifier AVANT l'INSERT (nice error message).
     * La contrainte PostgreSQL EXCLUDE reste le filet de sécurité.
     */
    boolean existsOverlappingBooking(UUID vehicleId,
                                     LocalDateTime startDate,
                                     LocalDateTime endDate);

    boolean deleteById(UUID id);

    /** Réservations en attente du propriétaire dont l'échéance de confirmation est passée. */
    List<UUID> findIdsAwaitingConfirmationBefore(Instant now);
}