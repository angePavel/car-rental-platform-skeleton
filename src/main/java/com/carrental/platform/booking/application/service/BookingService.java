package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.BookingQueryUseCase;
import com.carrental.platform.booking.application.port.in.CreateBookingCommand;
import com.carrental.platform.booking.application.port.in.CreateBookingUseCase;
import com.carrental.platform.booking.application.port.in.CreatedBooking;
import com.carrental.platform.booking.application.port.out.BookingPaymentPort.PaymentLink;
import com.carrental.platform.booking.application.port.out.BookingPaymentPort.PaymentRequest;
import com.carrental.platform.booking.application.port.out.BookingPaymentPort;
import com.carrental.platform.booking.application.port.out.BookingRepositoryPort;
import com.carrental.platform.booking.application.port.out.UserLookupPort;
import com.carrental.platform.booking.application.port.out.VehicleLookupPort;
import com.carrental.platform.booking.domain.event.BookingCreatedEvent;
import com.carrental.platform.booking.domain.exception.IdempotencyKeyReusedException;
import com.carrental.platform.booking.domain.exception.InvalidBookingDatesException;
import com.carrental.platform.booking.domain.exception.RenterCannotRentException;
import com.carrental.platform.booking.domain.exception.VehicleNotAvailableException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingPeriod;
import com.carrental.platform.booking.domain.model.BookingStatus;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Création et lecture des réservations.
 * (Confirmation, annulation et réactions au paiement : voir BookingLifecycleService.)
 *
 * Orchestre :
 *   - le domaine (règles de dates, chevauchement, prix)
 *   - les ports OUT : persistance + user + vehicle + paiement
 *
 * ⚠️ Aucun détail technique.
 */
@Service
public class BookingService implements CreateBookingUseCase, BookingQueryUseCase {

    private static final DateTimeFormatter DESCRIPTION_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final BookingRepositoryPort bookingRepository;
    private final VehicleLookupPort vehicleLookup;
    private final UserLookupPort userLookup;
    private final BookingPaymentPort payment;
    private final BookingDeadlines deadlines;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public BookingService(BookingRepositoryPort bookingRepository,
                          VehicleLookupPort vehicleLookup,
                          UserLookupPort userLookup,
                          BookingPaymentPort payment,
                          BookingDeadlines deadlines,
                          ApplicationEventPublisher eventPublisher,
                          Clock clock) {
        this.bookingRepository = bookingRepository;
        this.vehicleLookup = vehicleLookup;
        this.userLookup = userLookup;
        this.payment = payment;
        this.deadlines = deadlines;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    // ================================================================
    // CreateBookingUseCase
    // ================================================================

    @Override
    @Transactional
    public CreatedBooking createBooking(CreateBookingCommand command) {

        // 1. IDEMPOTENCE : si la requête a déjà été traitée, on renvoie la réservation existante
        //    … à condition que ce soit bien LA MÊME demande (sinon le client réutilise la clé par erreur)
        Optional<Booking> existing = bookingRepository.findByClientRequestId(command.clientRequestId());
        if (existing.isPresent()) {
            if (!isSameRequest(existing.get(), command)) {
                throw new IdempotencyKeyReusedException(command.clientRequestId(), existing.get().id());
            }
            return replay(existing.get());
        }

        // 2. VALIDATION des dates : BookingPeriod refuse une période incohérente dès sa construction.
        //    Seule reste ici la règle qui dépend de l'heure actuelle.
        BookingPeriod period = new BookingPeriod(command.startDate(), command.endDate());
        if (period.startsBefore(LocalDateTime.now(clock))) {
            throw new InvalidBookingDatesException("La date de début ne peut pas être dans le passé");
        }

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
        BigDecimal totalPrice = dailyPrice.multiply(BigDecimal.valueOf(period.billableDays()));

        // Récupération du owner (utile pour l'event)
        UUID vehicleOwnerId = vehicleLookup.getOwnerId(command.vehicleId())
                .orElseThrow(() -> new VehicleNotAvailableException(
                        command.vehicleId(), command.startDate(), command.endDate()));

        // 7. CRÉATION + PERSISTANCE : le créneau est tenu le temps du paiement
        Instant paymentDeadline = clock.instant().plus(deadlines.paymentWindow());
        Booking saved = bookingRepository.save(Booking.awaitingPayment(
                command.vehicleId(), command.renterId(), period, totalPrice,
                command.clientRequestId(), paymentDeadline));

        // 8. OUVERTURE DU PAIEMENT (empreinte). En dernier : si le prestataire est indisponible,
        //    l'exception annule la transaction et aucune réservation orpheline ne reste en base.
        PaymentLink link = payment.requestPayment(paymentRequest(saved));

        // ⚠️ PUBLIER L'EVENT après le save, DANS la transaction
        eventPublisher.publishEvent(new BookingCreatedEvent(
                saved.id(),
                saved.vehicleId(),
                saved.renterId(),
                vehicleOwnerId,
                saved.startDate(),
                saved.endDate(),
                saved.totalPrice()
        ));

        return new CreatedBooking(saved, link.url(), link.expiresAt());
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

    /**
     * Requête rejouée : même réservation, et même page de paiement si elle attend encore
     * (l'ouverture du paiement est idempotente côté payment).
     */
    private CreatedBooking replay(Booking booking) {
        if (booking.status() != BookingStatus.AWAITING_PAYMENT) {
            return new CreatedBooking(booking, null, null);
        }
        PaymentLink link = payment.requestPayment(paymentRequest(booking));
        return new CreatedBooking(booking, link.url(), link.expiresAt());
    }

    private PaymentRequest paymentRequest(Booking booking) {
        String description = "Location du " + booking.startDate().format(DESCRIPTION_DATE)
                + " au " + booking.endDate().format(DESCRIPTION_DATE);
        return new PaymentRequest(booking.id(), booking.renterId(), booking.totalPrice(),
                description, booking.paymentDeadline());
    }

    private boolean isSameRequest(Booking existing, CreateBookingCommand command) {
        return existing.vehicleId().equals(command.vehicleId())
                && existing.renterId().equals(command.renterId())
                && existing.startDate().equals(command.startDate())
                && existing.endDate().equals(command.endDate());
    }
}
