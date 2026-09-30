package com.carrental.platform.payment.application.service.fake;

import com.carrental.platform.payment.application.port.out.BookingLookupPort;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class FakeBookingLookup implements BookingLookupPort {

    private record BookingInfo(BigDecimal totalPrice, UUID renterId, boolean payable) {}

    private final Map<UUID, BookingInfo> bookings = new HashMap<>();

    @Override
    public boolean isPayable(UUID bookingId) {
        BookingInfo info = bookings.get(bookingId);
        return info != null && info.payable();
    }

    @Override
    public Optional<BigDecimal> getTotalPrice(UUID bookingId) {
        return Optional.ofNullable(bookings.get(bookingId)).map(BookingInfo::totalPrice);
    }

    @Override
    public Optional<UUID> getRenterId(UUID bookingId) {
        return Optional.ofNullable(bookings.get(bookingId)).map(BookingInfo::renterId);
    }

    public void registerPayableBooking(UUID bookingId, BigDecimal totalPrice, UUID renterId) {
        bookings.put(bookingId, new BookingInfo(totalPrice, renterId, true));
    }

    public void registerNotPayableBooking(UUID bookingId, BigDecimal totalPrice, UUID renterId) {
        bookings.put(bookingId, new BookingInfo(totalPrice, renterId, false));
    }

    public void clear() { bookings.clear(); }
}