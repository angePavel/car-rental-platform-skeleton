package com.carrental.platform.booking.application.service.fake;

import com.carrental.platform.FakePages;
import com.carrental.platform.booking.application.port.out.BookingRepositoryPort;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;

public class FakeBookingRepository implements BookingRepositoryPort {

    private static final Set<BookingStatus> ACTIVE_STATUSES =
            EnumSet.of(BookingStatus.AWAITING_PAYMENT, BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final Map<UUID, Booking> storage = new HashMap<>();

    @Override
    public Booking save(Booking booking) {
        UUID id = booking.id() != null ? booking.id() : UUID.randomUUID();
        Booking saved = new Booking(
                id, booking.vehicleId(), booking.renterId(),
                booking.startDate(), booking.endDate(), booking.totalPrice(),
                booking.status(), booking.clientRequestId(),
                booking.paymentDeadline(), booking.confirmationDeadline()
        );
        storage.put(id, saved);
        return saved;
    }

    @Override
    public Optional<Booking> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<Booking> findByClientRequestId(UUID clientRequestId) {
        return storage.values().stream()
                .filter(b -> b.clientRequestId().equals(clientRequestId))
                .findFirst();
    }

    @Override
    public boolean existsByClientRequestId(UUID clientRequestId) {
        return findByClientRequestId(clientRequestId).isPresent();
    }

    @Override
    public PageResult<Booking> findAll(PageQuery query) {
        return FakePages.slice(findAll(), query);
    }

    /** Toutes les données, pour les assertions des tests (hors port). */
    public List<Booking> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Booking> findByRenterId(UUID renterId) {
        return storage.values().stream()
                .filter(b -> b.renterId().equals(renterId))
                .toList();
    }

    @Override
    public List<Booking> findByVehicleId(UUID vehicleId) {
        return storage.values().stream()
                .filter(b -> b.vehicleId().equals(vehicleId))
                .toList();
    }

    @Override
    public boolean existsOverlappingBooking(UUID vehicleId, LocalDateTime startDate, LocalDateTime endDate) {
        return storage.values().stream()
                .filter(b -> b.vehicleId().equals(vehicleId))
                .filter(b -> ACTIVE_STATUSES.contains(b.status()))
                .anyMatch(b -> b.overlapsWith(startDate, endDate));
    }

    @Override
    public List<UUID> findIdsAwaitingConfirmationBefore(Instant now) {
        return storage.values().stream()
                .filter(b -> b.status() == BookingStatus.PENDING)
                .filter(b -> b.confirmationDeadline() != null && !b.confirmationDeadline().isAfter(now))
                .map(Booking::id)
                .toList();
    }

    @Override
    public boolean deleteById(UUID id) {
        return storage.remove(id) != null;
    }

    public void clear() { storage.clear(); }
    public void forceInsert(Booking booking) { storage.put(booking.id(), booking); }
}