package com.carrental.platform.booking.domain.model;

import com.carrental.platform.booking.domain.exception.InvalidBookingDatesException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test du domaine pur : ni Spring, ni base, ni faux adaptateur. Juste des objets.
 */
@DisplayName("BookingPeriod - Value Object")
class BookingPeriodTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2030, 1, 14, 10, 0);

    @Nested
    @DisplayName("Construction (always valid)")
    class Construction {

        @Test
        @DisplayName("Refuse une date manquante")
        void should_reject_missing_date() {
            assertThatThrownBy(() -> new BookingPeriod(null, T0))
                    .isInstanceOf(InvalidBookingDatesException.class);
            assertThatThrownBy(() -> new BookingPeriod(T0, null))
                    .isInstanceOf(InvalidBookingDatesException.class);
        }

        @Test
        @DisplayName("Refuse une fin égale ou antérieure au début")
        void should_reject_end_not_after_start() {
            assertThatThrownBy(() -> new BookingPeriod(T0, T0))
                    .isInstanceOf(InvalidBookingDatesException.class);
            assertThatThrownBy(() -> new BookingPeriod(T0, T0.minusMinutes(1)))
                    .isInstanceOf(InvalidBookingDatesException.class);
        }
    }

    @ParameterizedTest(name = "{0} min → {1} jour(s)")
    @CsvSource({
            "60,   1",    // 1h
            "1440, 1",    // 24h pile
            "1470, 1",    // 24h30 : les minutes au-delà de l'heure entière ne comptent pas
            "1500, 2",    // 25h : le 2e jour commence à la 25e heure
            "2940, 3"     // 49h
    })
    @DisplayName("billableDays : arrondi au jour supérieur sur les heures entières")
    void should_round_up_whole_hours_to_days(long minutes, long expectedDays) {
        BookingPeriod period = new BookingPeriod(T0, T0.plusMinutes(minutes));

        assertThat(period.billableDays()).isEqualTo(expectedDays);
    }

    @Nested
    @DisplayName("Chevauchement [start, end)")
    class Overlap {

        private final BookingPeriod tenToNoon = new BookingPeriod(T0, T0.plusHours(2));

        @Test
        @DisplayName("Deux périodes qui se recouvrent se chevauchent")
        void should_overlap() {
            assertThat(tenToNoon.overlaps(new BookingPeriod(T0.plusHours(1), T0.plusHours(3)))).isTrue();
        }

        @Test
        @DisplayName("Deux périodes bout à bout ne se chevauchent pas")
        void should_not_overlap_back_to_back() {
            assertThat(tenToNoon.overlaps(new BookingPeriod(T0.plusHours(2), T0.plusHours(4)))).isFalse();
            assertThat(tenToNoon.overlaps(new BookingPeriod(T0.minusHours(2), T0))).isFalse();
        }

        @Test
        @DisplayName("Une période incluse dans une autre la chevauche")
        void should_overlap_when_contained() {
            assertThat(tenToNoon.overlaps(new BookingPeriod(T0.plusMinutes(30), T0.plusMinutes(90)))).isTrue();
        }
    }
}
