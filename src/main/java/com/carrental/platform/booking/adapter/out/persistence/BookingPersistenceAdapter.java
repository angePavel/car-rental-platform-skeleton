package com.carrental.platform.booking.adapter.out.persistence;

import com.carrental.platform.booking.application.port.out.BookingRepositoryPort;
import com.carrental.platform.booking.domain.exception.DuplicateBookingRequestException;
import com.carrental.platform.booking.domain.exception.VehicleNotAvailableException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.shared.adapter.out.persistence.ConstraintViolations;
import com.carrental.platform.shared.adapter.out.persistence.SpringDataPages;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter de persistance : implémente BookingRepositoryPort.
 */
@Component
public class BookingPersistenceAdapter implements BookingRepositoryPort {

    /** Tri stable, obligatoire pour une pagination fiable. */
    private static final Sort SORT = Sort.by(Sort.Direction.DESC, "startDate").and(Sort.by("id"));

    private final BookingJpaRepository jpaRepository;
    private final BookingPersistenceMapper mapper;

    public BookingPersistenceAdapter(BookingJpaRepository jpaRepository,
                                     BookingPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    /**
     * ⚠️ saveAndFlush (et non save) : on force l'INSERT/UPDATE maintenant, pour que
     * une violation de contrainte éclate ICI et soit traduite en exception métier,
     * au lieu d'éclater plus tard au commit sous forme d'erreur technique (500).
     */
    @Override
    public Booking save(Booking booking) {
        try {
            BookingEntity saved = jpaRepository.saveAndFlush(toEntityForSave(booking));
            return mapper.toDomain(saved);
        } catch (DataIntegrityViolationException e) {
            throw translate(e, booking);
        }
    }

    /**
     * Deux requêtes concurrentes ont passé les vérifications du service :
     * c'est la base qui a tranché, on renvoie la même erreur métier que le service.
     */
    private RuntimeException translate(DataIntegrityViolationException e, Booking booking) {
        if (ConstraintViolations.isViolationOf(e, "no_overlapping_bookings")) {
            return new VehicleNotAvailableException(booking.vehicleId(), booking.startDate(), booking.endDate());
        }
        if (ConstraintViolations.isViolationOf(e, "bookings_client_request_id_key")) {
            return new DuplicateBookingRequestException(booking.clientRequestId());
        }
        return e;
    }

    /**
     * ⚠️ Le domaine ne porte pas la version (@Version) de l'entité.
     * Pour une MISE À JOUR, on ne peut donc pas reconstruire une entité neuve
     * (id renseigné + version null → Hibernate la rejette comme "detached").
     * On recharge l'entité gérée, qui connaît sa version, et on y recopie
     * l'état du domaine : Hibernate incrémente la version au flush.
     */
    private BookingEntity toEntityForSave(Booking booking) {
        if (booking.id() == null) {
            return mapper.toEntity(booking);   // création
        }
        BookingEntity existing = jpaRepository.findById(booking.id())
                .orElseThrow(() -> new IllegalStateException(
                        "Impossible de mettre à jour la réservation inexistante " + booking.id()));
        mapper.updateEntity(existing, booking);
        return existing;
    }

    @Override
    public Optional<Booking> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Booking> findByClientRequestId(UUID clientRequestId) {
        return jpaRepository.findByClientRequestId(clientRequestId).map(mapper::toDomain);
    }

    @Override
    public boolean existsByClientRequestId(UUID clientRequestId) {
        return jpaRepository.existsByClientRequestId(clientRequestId);
    }

    @Override
    public PageResult<Booking> findAll(PageQuery query) {
        return SpringDataPages.toPageResult(
                jpaRepository.findAll(SpringDataPages.toPageable(query, SORT)),
                mapper::toDomain);
    }

    @Override
    public List<Booking> findByRenterId(UUID renterId) {
        return jpaRepository.findByRenterId(renterId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Booking> findByVehicleId(UUID vehicleId) {
        return jpaRepository.findByVehicleId(vehicleId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsOverlappingBooking(UUID vehicleId,
                                            LocalDateTime startDate,
                                            LocalDateTime endDate) {
        return jpaRepository.existsOverlappingBooking(vehicleId, startDate, endDate);
    }

    @Override
    public List<UUID> findIdsAwaitingConfirmationBefore(Instant now) {
        return jpaRepository.findIdsAwaitingConfirmationBefore(now);
    }

    @Override
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) return false;
        jpaRepository.deleteById(id);
        return true;
    }
}