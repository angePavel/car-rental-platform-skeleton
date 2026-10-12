package com.carrental.platform.booking.application.service;

import com.carrental.platform.booking.application.port.in.CancelBookingUseCase;
import com.carrental.platform.booking.application.port.in.ConfirmBookingUseCase;
import com.carrental.platform.booking.application.port.in.internal.ExpireOverdueBookingsUseCase;
import com.carrental.platform.booking.application.port.in.internal.HandleBookingPaymentUseCase;
import com.carrental.platform.booking.application.port.out.BookingPaymentPort;
import com.carrental.platform.booking.application.port.out.BookingRepositoryPort;
import com.carrental.platform.booking.application.port.out.VehicleLookupPort;
import com.carrental.platform.booking.domain.event.BookingAwaitingConfirmationEvent;
import com.carrental.platform.booking.domain.event.BookingCancellationReason;
import com.carrental.platform.booking.domain.event.BookingCancelledEvent;
import com.carrental.platform.booking.domain.event.BookingConfirmedEvent;
import com.carrental.platform.booking.domain.exception.BookingNotFoundException;
import com.carrental.platform.booking.domain.exception.BookingPaymentFailedException;
import com.carrental.platform.booking.domain.exception.InvalidBookingStateException;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.booking.domain.model.BookingStatus;
import com.carrental.platform.booking.domain.model.RefundPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Vie d'une réservation après sa création : confirmation par le propriétaire, annulation,
 * réactions à l'évolution du paiement, échéances dépassées.
 *
 * ⚠️ Les réactions aux événements de paiement sont idempotentes et tolèrent le désordre :
 * on ne fait rien si la réservation n'est plus dans l'état attendu.
 */
@Service
public class BookingLifecycleService
        implements ConfirmBookingUseCase, CancelBookingUseCase, HandleBookingPaymentUseCase, ExpireOverdueBookingsUseCase {

    private static final Logger log = LoggerFactory.getLogger(BookingLifecycleService.class);

    private final BookingRepositoryPort bookingRepository;
    private final VehicleLookupPort vehicleLookup;
    private final BookingPaymentPort payment;
    private final RefundPolicy refundPolicy;
    private final BookingDeadlines deadlines;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public BookingLifecycleService(BookingRepositoryPort bookingRepository,
                                   VehicleLookupPort vehicleLookup,
                                   BookingPaymentPort payment,
                                   RefundPolicy refundPolicy,
                                   BookingDeadlines deadlines,
                                   ApplicationEventPublisher eventPublisher,
                                   Clock clock) {
        this.bookingRepository = bookingRepository;
        this.vehicleLookup = vehicleLookup;
        this.payment = payment;
        this.refundPolicy = refundPolicy;
        this.deadlines = deadlines;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    // ================================================================
    // ConfirmBookingUseCase
    // ================================================================

    /**
     * ⚠️ noRollbackFor : si le débit échoue, on ANNULE la réservation puis on signale l'échec.
     * Sans cette option, l'exception annulerait aussi l'annulation.
     */
    @Override
    @Transactional(noRollbackFor = BookingPaymentFailedException.class)
    public Booking confirmBooking(UUID bookingId) {
        Booking booking = load(bookingId);

        if (!booking.isConfirmable(clock)) {
            throw new InvalidBookingStateException(bookingId, booking.status(),
                    "Cette réservation ne peut pas être confirmée (statut " + booking.status()
                            + ", échéance de confirmation ou date de début dépassée)");
        }

        // Débit réel des fonds bloqués
        if (!payment.capture(bookingId)) {
            cancel(booking, BookingCancellationReason.PAYMENT_FAILED);
            throw new BookingPaymentFailedException(bookingId);
        }

        return confirm(booking);
    }

    // ================================================================
    // CancelBookingUseCase
    // ================================================================

    @Override
    @Transactional
    public Booking cancelBooking(UUID bookingId) {
        Booking booking = load(bookingId);

        if (!booking.isCancellable(clock)) {
            throw new InvalidBookingStateException(bookingId, booking.status(),
                    "Cette réservation ne peut pas être annulée (statut " + booking.status()
                            + " ou date de début déjà passée)");
        }

        switch (booking.status()) {
            // Rien n'est débité : on ferme la page de paiement ou on libère l'empreinte
            case AWAITING_PAYMENT, PENDING -> payment.cancel(bookingId);
            // Déjà débité : remboursement selon la politique en vigueur
            case CONFIRMED -> {
                BigDecimal refund = refundPolicy.refundableAmount(booking, LocalDateTime.now(clock));
                if (refund.signum() > 0) {
                    payment.refund(bookingId, refund);
                }
            }
            default -> throw new IllegalStateException("Statut non annulable : " + booking.status());
        }

        return cancel(booking, BookingCancellationReason.CANCELLED_BY_USER);
    }

    // ================================================================
    // HandleBookingPaymentUseCase (réactions aux événements de payment)
    // ================================================================

    @Override
    @Transactional
    public void onPaymentAuthorized(UUID bookingId) {
        bookingRepository.findById(bookingId).ifPresent(booking -> {
            switch (booking.status()) {
                case AWAITING_PAYMENT -> submitToOwner(booking);
                // Annulée entre-temps (délai dépassé, annulation…) : on ne garde pas les fonds bloqués
                case CANCELLED -> payment.cancel(bookingId);
                default -> { }   // déjà traité (événement rejoué)
            }
        });
    }

    @Override
    @Transactional
    public void onCheckoutExpired(UUID bookingId) {
        bookingRepository.findById(bookingId)
                .filter(booking -> booking.status() == BookingStatus.AWAITING_PAYMENT)
                .ifPresent(booking -> cancel(booking, BookingCancellationReason.PAYMENT_NOT_COMPLETED));
    }

    @Override
    @Transactional
    public void onAuthorizationExpired(UUID bookingId) {
        bookingRepository.findById(bookingId)
                .filter(booking -> booking.status() == BookingStatus.PENDING)
                .ifPresent(booking -> cancel(booking, BookingCancellationReason.PAYMENT_FAILED));
    }

    @Override
    @Transactional
    public void onPaymentCaptured(UUID bookingId) {
        bookingRepository.findById(bookingId).ifPresent(booking -> {
            switch (booking.status()) {
                // La confirmation avait échoué APRÈS le débit : on la rattrape
                case PENDING -> confirm(booking);
                // Débité pour une réservation annulée : l'argent doit être rendu
                case CANCELLED -> {
                    log.warn("Paiement débité pour la réservation annulée {} : remboursement", bookingId);
                    payment.refund(bookingId, booking.totalPrice());
                }
                default -> { }
            }
        });
    }

    // ================================================================
    // ExpireOverdueBookingsUseCase
    // ================================================================

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findOverdueBookingIds() {
        return bookingRepository.findIdsAwaitingConfirmationBefore(clock.instant());
    }

    @Override
    @Transactional
    public void expireIfOverdue(UUID bookingId) {
        bookingRepository.findById(bookingId)
                .filter(booking -> booking.isConfirmationOverdue(clock))
                .ifPresent(booking -> {
                    payment.cancel(bookingId);   // libère l'empreinte
                    cancel(booking, BookingCancellationReason.OWNER_DID_NOT_CONFIRM);
                });
    }

    // ================================================================
    // Transitions communes
    // ================================================================

    private void submitToOwner(Booking booking) {
        Instant deadline = clock.instant().plus(deadlines.ownerConfirmationWindow());
        Booking pending = bookingRepository.save(booking.paymentAuthorized(deadline));
        eventPublisher.publishEvent(new BookingAwaitingConfirmationEvent(
                pending.id(), pending.vehicleId(), pending.renterId(), ownerOf(pending),
                pending.startDate(), pending.endDate(), pending.totalPrice(), deadline));
    }

    private Booking confirm(Booking booking) {
        Booking confirmed = bookingRepository.save(booking.withStatus(BookingStatus.CONFIRMED));
        eventPublisher.publishEvent(new BookingConfirmedEvent(
                confirmed.id(), confirmed.vehicleId(), confirmed.renterId()));
        return confirmed;
    }

    private Booking cancel(Booking booking, BookingCancellationReason reason) {
        Booking cancelled = bookingRepository.save(booking.withStatus(BookingStatus.CANCELLED));
        eventPublisher.publishEvent(new BookingCancelledEvent(
                cancelled.id(), cancelled.vehicleId(), cancelled.renterId(), ownerOf(booking),
                reason, booking.wasSubmittedToOwner()));
        return cancelled;
    }

    private UUID ownerOf(Booking booking) {
        return vehicleLookup.getOwnerId(booking.vehicleId()).orElse(null);
    }

    private Booking load(UUID bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
    }
}
