package com.carrental.platform.booking.adapter.in.scheduling;

import com.carrental.platform.booking.application.port.in.internal.ExpireOverdueBookingsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Annule régulièrement les réservations que le propriétaire n'a pas confirmées à temps
 * (et libère l'empreinte du locataire).
 */
@Component
public class BookingDeadlineScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingDeadlineScheduler.class);

    private final ExpireOverdueBookingsUseCase expireOverdueBookings;

    public BookingDeadlineScheduler(ExpireOverdueBookingsUseCase expireOverdueBookings) {
        this.expireOverdueBookings = expireOverdueBookings;
    }

    @Scheduled(fixedDelayString = "${booking.deadline-check-interval}")
    public void expireOverdueBookings() {
        List<UUID> overdue = expireOverdueBookings.findOverdueBookingIds();
        for (UUID bookingId : overdue) {
            try {
                expireOverdueBookings.expireIfOverdue(bookingId);
            } catch (RuntimeException e) {
                // Une réservation en échec (prestataire injoignable…) n'empêche pas les autres :
                // elle sera retentée au prochain passage
                log.warn("Expiration de la réservation {} impossible pour l'instant : {}", bookingId, e.getMessage());
            }
        }
        if (!overdue.isEmpty()) {
            log.info("{} réservation(s) non confirmée(s) à temps traitée(s)", overdue.size());
        }
    }
}
