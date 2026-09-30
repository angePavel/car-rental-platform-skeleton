package com.carrental.platform.booking.adapter.out.persistence;

import com.carrental.platform.booking.application.port.out.BookingRepositoryPort;
import com.carrental.platform.booking.domain.model.Booking;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter de persistance : implémente BookingRepositoryPort.
 */
@Component
public class BookingPersistenceAdapter implements BookingRepositoryPort {

    private final BookingJpaRepository jpaRepository;
    private final BookingPersistenceMapper mapper;

    public BookingPersistenceAdapter(BookingJpaRepository jpaRepository,
                                     BookingPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Booking save(Booking booking) {
        BookingEntity saved = jpaRepository.save(toEntityForSave(booking));
        return mapper.toDomain(saved);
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
    public List<Booking> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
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
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) return false;
        jpaRepository.deleteById(id);
        return true;
    }
}