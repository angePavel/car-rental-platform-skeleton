package com.carrental.platform.payment.adapter.out.external;

import com.carrental.platform.booking.application.port.in.BookingQueryUseCase;
import com.carrental.platform.booking.domain.model.Booking;
import com.carrental.platform.payment.application.port.out.BookingLookupPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter inter-modules : implémente BookingLookupPort (défini par payment)
 * en appelant BookingQueryUseCase (API publique de booking).
 */
@Component
public class BookingLookupAdapter implements BookingLookupPort {

    private final BookingQueryUseCase bookingQueryUseCase;

    public BookingLookupAdapter(BookingQueryUseCase bookingQueryUseCase) {
        this.bookingQueryUseCase = bookingQueryUseCase;
    }

    @Override
    public boolean isPayable(UUID bookingId) {
        return bookingQueryUseCase.findById(bookingId)
                .map(Booking::isPayable)
                .orElse(false);
    }

    @Override
    public Optional<BigDecimal> getTotalPrice(UUID bookingId) {
        return bookingQueryUseCase.findById(bookingId)
                .map(Booking::totalPrice);
    }

    @Override
    public Optional<UUID> getRenterId(UUID bookingId) {
        return bookingQueryUseCase.findById(bookingId)
                .map(Booking::renterId);
    }
}