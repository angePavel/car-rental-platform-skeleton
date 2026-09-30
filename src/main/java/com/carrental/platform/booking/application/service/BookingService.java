package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.*;
import com.carrental.platform.booking.application.port.out.BookingRepositoryPort;
import com.carrental.platform.booking.application.port.out.UserLookupPort;
import com.carrental.platform.booking.application.port.out.VehicleLookupPort;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.booking.domain.event.BookingCreatedEvent;
import com.carrental.platform.booking.domain.exception.*;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implémentation des cas d'utilisation du module booking.
 *
 * Orchestre :
 *   - le domaine (règles de dates, chevauchement, prix)
 *   - 3 ports OUT : persistance + user + vehicle
 *
 * ⚠️ Aucun détail technique.
 */
@Service
public class BookingService implements CreateBookingUseCase, CancelBookingUseCase, BookingQueryUseCase, ConfirmBookingUseCase {

    private final BookingRepositoryPort bookingRepository;
    private final VehicleLookupPort vehicleLookup;
    private final UserLookupPort userLookup;
    private final ApplicationEventPublisher eventPublisher;

    public BookingService(BookingRepositoryPort bookingRepository,
                          VehicleLookupPort vehicleLookup,
                          UserLookupPort userLookup,
                          ApplicationEventPublisher eventPublisher) {
        this.bookingRepository = bookingRepository;
        this.vehicleLookup = vehicleLookup;
        this.userLookup = userLookup;
        this.eventPublisher = eventPublisher;
    }

    // ================================================================
    // CreateBookingUseCase
    // ================================================================

    @Override
    @Transactional
    public Booking createBooking(CreateBookingCommand command) {

        // 1. IDEMPOTENCE : si la requête a déjà été traitée, on renvoie la réservation existante
        //    … à condition que ce soit bien LA MÊME demande (sinon le client réutilise la clé par erreur)
        Optional<Booking> existing = bookingRepository.findByClientRequestId(command.clientRequestId());
        if (existing.isPresent()) {
            if (!isSameRequest(existing.get(), command)) {
                throw new IdempotencyKeyReusedException(command.clientRequestId(), existing.get().id());
            }
            return existing.get();
        }

        // 2. VALIDATION des dates (règles métier pures)
        validateDates(command);

        // 3. VÉRIFICATION du locataire (appel inter-modules vers user)
        if (!userLookup.canRent(command.renterId())) {
            throw new RenterCannotRentException(command.renterId());
        }

        // 4. VÉRIFICATION du véhicule (appel inter-modules vers vehicle)
        if (!vehicleLookup.canBeRented(command.vehicleId())) {
            throw new VehicleNotAvailableException(
                    command.vehicleId(), command.startDate(), command.endDate());
        }

        BigDecimal dailyPrice = vehicleLookup.getDailyPrice(command.vehicleId())
                .orElseThrow(() -> new VehicleNotAvailableException(
                        command.vehicleId(), command.startDate(), command.endDate()));

        // 5. VÉRIFICATION de chevauchement (SELECT préventif, message d'erreur propre)
        //    ⚠️ La contrainte PostgreSQL EXCLUDE reste le filet de sécurité en cas de race.
        if (bookingRepository.existsOverlappingBooking(
                command.vehicleId(), command.startDate(), command.endDate())) {
            throw new VehicleNotAvailableException(
                    command.vehicleId(), command.startDate(), command.endDate());
        }

        // 6. CALCUL du prix total
        long durationInDays = computeDurationInDays(command.startDate(), command.endDate());
        BigDecimal totalPrice = dailyPrice.multiply(BigDecimal.valueOf(durationInDays));


        // Récupération du owner (utile pour l'event)
        UUID vehicleOwnerId = vehicleLookup.getOwnerId(command.vehicleId())
                .orElseThrow(() -> new VehicleNotAvailableException(
                        command.vehicleId(), command.startDate(), command.endDate()));

        // 7. CRÉATION de l'objet métier
        Booking newBooking = new Booking(
                null,                           // ID généré par la persistance
                command.vehicleId(),
                command.renterId(),
                command.startDate(),
                command.endDate(),
                totalPrice,
                BookingStatus.PENDING,          // ← en attente de confirmation du propriétaire
                command.clientRequestId()
        );

        // 8. PERSISTANCE
        Booking saved =  bookingRepository.save(newBooking);

        // ⚠️ PUBLIER L'EVENT après le save, DANS la transaction
        eventPublisher.publishEvent(new BookingCreatedEvent(
                saved.id(),
                saved.vehicleId(),
                saved.renterId(),
                vehicleOwnerId,          // ← on passe le owner pour le listener
                saved.startDate(),
                saved.endDate(),
                saved.totalPrice()
        ));


    return saved;

    }

    @Override
    @Transactional
    public Booking confirmBooking(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));

        if (!booking.isConfirmable()) {
            throw new InvalidBookingStateException(bookingId, booking.status(),
                    "Cette réservation ne peut pas être confirmée (statut " + booking.status()
                            + " ou date de début déjà passée)");
        }

        Booking confirmed = booking.withStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(confirmed);

        // Publier l'événement
        eventPublisher.publishEvent(new BookingConfirmedEvent(
                saved.id(),
                saved.vehicleId(),
                saved.renterId()
        ));

        return saved;
    }

    // ================================================================
    // CancelBookingUseCase
    // ================================================================

    @Override
    @Transactional
    public Booking cancelBooking(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));

        if (!booking.isCancellable()) {
            throw new InvalidBookingStateException(bookingId, booking.status(),
                    "Cette réservation ne peut pas être annulée (statut " + booking.status()
                            + " ou date de début déjà passée)");
        }

        Booking cancelled = booking.withStatus(BookingStatus.CANCELLED);
        Booking saved =  bookingRepository.save(cancelled);

        eventPublisher.publishEvent(new BookingCancelledEvent(
                saved.id(),
                saved.vehicleId(),
                saved.renterId()
        ));
        return saved;
    }

    // ================================================================
    // BookingQueryUseCase
    // ================================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Booking> findById(UUID id) {
        return bookingRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Booking> findAll(PageQuery query) {
        return bookingRepository.findAll(query);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByRenterId(UUID renterId) {
        return bookingRepository.findByRenterId(renterId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByVehicleId(UUID vehicleId) {
        return bookingRepository.findByVehicleId(vehicleId);
    }

    // ================================================================
    // Helpers privés
    // ================================================================

    private boolean isSameRequest(Booking existing, CreateBookingCommand command) {
        return existing.vehicleId().equals(command.vehicleId())
                && existing.renterId().equals(command.renterId())
                && existing.startDate().equals(command.startDate())
                && existing.endDate().equals(command.endDate());
    }

    private void validateDates(CreateBookingCommand command) {
        if (command.startDate() == null || command.endDate() == null) {
            throw new InvalidBookingDatesException("Les dates sont obligatoires");
        }
        if (!command.endDate().isAfter(command.startDate())) {
            throw new InvalidBookingDatesException(
                    "La date de fin doit être strictement après la date de début");
        }
        if (command.startDate().isBefore(LocalDateTime.now())) {
            throw new InvalidBookingDatesException(
                    "La date de début ne peut pas être dans le passé");
        }
    }

    /**
     * Nombre de jours facturés (arrondi au jour supérieur).
     * 25h → 2 jours facturés.
     */
    private long computeDurationInDays(LocalDateTime start, LocalDateTime end) {
        long hours = Duration.between(start, end).toHours();
        return (hours + 23) / 24;
    }
}