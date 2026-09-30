package com.carrental.platform.booking;

import com.carrental.platform.AbstractIntegrationTest;
import com.carrental.platform.booking.adapter.out.persistence.BookingEntity;
import com.carrental.platform.booking.adapter.out.persistence.BookingJpaRepository;
import com.carrental.platform.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Booking - Contrainte d'exclusion (overlap)")
class BookingOverlapIT extends AbstractIntegrationTest {

    @Autowired
    private BookingJpaRepository bookingJpaRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private BookingTestData testData;
    private UUID renterId;
    private UUID vehicleId;

    @BeforeEach
    void insertRenterAndVehicle() {
        testData = new BookingTestData(jdbcTemplate);
        renterId = testData.insertVerifiedUser("BOTH");   // loue ET possède le véhicule
        vehicleId = insertVehicle();
    }

    private UUID insertVehicle() {
        return testData.insertAvailableVehicle(renterId, new BigDecimal("50.00"));
    }

    @Test
    @DisplayName("Deux réservations qui se chevauchent → PostgreSQL rejette")
    void should_reject_overlapping_booking() {
        LocalDateTime base = LocalDateTime.now().plusDays(10);

        // 1. Première réservation : 14h → 16h
        transactionTemplate.executeWithoutResult(status -> {
            bookingJpaRepository.saveAndFlush(BookingEntity.builder()
                    .vehicleId(vehicleId)
                    .renterId(renterId)
                    .startDate(base)
                    .endDate(base.plusHours(2))
                    .totalPrice(new BigDecimal("100.00"))
                    .status(BookingStatus.CONFIRMED)
                    .clientRequestId(UUID.randomUUID())
                    .build());
        });

        // 2. Deuxième réservation qui CHEVAUCHE : 15h → 17h
        //    → doit être rejetée par la contrainte no_overlapping_bookings
        assertThatThrownBy(() -> {
            transactionTemplate.executeWithoutResult(status -> {
                bookingJpaRepository.saveAndFlush(BookingEntity.builder()
                        .vehicleId(vehicleId)
                        .renterId(renterId)
                        .startDate(base.plusHours(1))   // ← chevauche
                        .endDate(base.plusHours(3))
                        .totalPrice(new BigDecimal("100.00"))
                        .status(BookingStatus.CONFIRMED)
                        .clientRequestId(UUID.randomUUID())
                        .build());
            });
        })
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("no_overlapping_bookings");
    }

    @Test
    @DisplayName("Deux réservations back-to-back → acceptées")
    void should_accept_back_to_back_bookings() {
        UUID vehicle = insertVehicle();  // véhicule différent
        LocalDateTime base = LocalDateTime.now().plusDays(20);

        // 1. Première réservation : 10h → 12h
        BookingEntity first = bookingJpaRepository.saveAndFlush(BookingEntity.builder()
                .vehicleId(vehicle)
                .renterId(renterId)
                .startDate(base)
                .endDate(base.plusHours(2))
                .totalPrice(new BigDecimal("100.00"))
                .status(BookingStatus.CONFIRMED)
                .clientRequestId(UUID.randomUUID())
                .build());

        // 2. Deuxième réservation qui commence EXACTEMENT à la fin de la première
        BookingEntity second = bookingJpaRepository.saveAndFlush(BookingEntity.builder()
                .vehicleId(vehicle)
                .renterId(renterId)
                .startDate(base.plusHours(2))    // ← colle parfaitement
                .endDate(base.plusHours(4))
                .totalPrice(new BigDecimal("100.00"))
                .status(BookingStatus.CONFIRMED)
                .clientRequestId(UUID.randomUUID())
                .build());

        assertThat(first.getId()).isNotNull();
        assertThat(second.getId()).isNotNull();
    }

    @Test
    @DisplayName("Réservation CANCELLED ne bloque pas un nouveau chevauchement")
    void should_allow_overlap_when_first_is_cancelled() {
        UUID vehicle = insertVehicle();
        LocalDateTime base = LocalDateTime.now().plusDays(30);

        // 1. Réservation CANCELLED : 10h → 12h
        transactionTemplate.executeWithoutResult(status -> {
            bookingJpaRepository.saveAndFlush(BookingEntity.builder()
                    .vehicleId(vehicle)
                    .renterId(renterId)
                    .startDate(base)
                    .endDate(base.plusHours(2))
                    .totalPrice(new BigDecimal("100.00"))
                    .status(BookingStatus.CANCELLED)     // ← CANCELLED
                    .clientRequestId(UUID.randomUUID())
                    .build());
        });

        // 2. Nouvelle réservation qui chevauche → AUTORISÉE
        transactionTemplate.executeWithoutResult(status -> {
            bookingJpaRepository.saveAndFlush(BookingEntity.builder()
                    .vehicleId(vehicle)
                    .renterId(renterId)
                    .startDate(base.plusHours(1))    // ← chevauche la CANCELLED
                    .endDate(base.plusHours(3))
                    .totalPrice(new BigDecimal("100.00"))
                    .status(BookingStatus.CONFIRMED)
                    .clientRequestId(UUID.randomUUID())
                    .build());
        });

        // Si on arrive ici sans exception → la contrainte a bien exclu le CANCELLED
    }
}