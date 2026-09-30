package com.carrental.platform.booking;

import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Insère en base les données dont une réservation a besoin (users, vehicles, bookings).
 * Public : réutilisé par les tests d'intégration du module payment.
 *
 * ⚠️ bookings a des clés étrangères vers users et vehicles :
 * le véhicule et le locataire doivent exister avant toute réservation.
 *
 * Insertion SQL directe : les tests du module booking ne dépendent
 * pas des repositories des modules user et vehicle.
 * Username, email et plaque sont dérivés d'un UUID pour rester uniques
 * même si le conteneur PostgreSQL est réutilisé entre deux exécutions.
 */
public final class BookingTestData {

    private final JdbcTemplate jdbcTemplate;

    public BookingTestData(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Utilisateur KYC vérifié avec le rôle donné (RENTER, OWNER ou BOTH).
     */
    public UUID insertVerifiedUser(String role) {
        UUID id = UUID.randomUUID();
        String suffix = id.toString().substring(0, 8);
        jdbcTemplate.update("""
                INSERT INTO users (id, username, firstname, lastname, email, password, role, kyc_status)
                VALUES (?, ?, 'Test', 'User', ?, 'hashed', ?, 'VERIFIED')
                """, id, "user_" + suffix, "user_" + suffix + "@test.fr", role);
        return id;
    }

    /**
     * Véhicule AVAILABLE appartenant à ownerId.
     */
    public UUID insertAvailableVehicle(UUID ownerId, BigDecimal dailyPrice) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO vehicles (id, owner_id, brand, model, year, license_plate,
                                      daily_price, city, latitude, longitude, status)
                VALUES (?, ?, 'Renault', 'Clio', 2022, ?, ?, 'Paris', 48.85, 2.35, 'AVAILABLE')
                """, id, ownerId, "IT-" + id.toString().substring(0, 8), dailyPrice);
        return id;
    }

    /**
     * Réservation avec le statut donné, dans 5 jours, pour un nouveau locataire et un nouveau véhicule.
     */
    public UUID insertBooking(String status, BigDecimal totalPrice) {
        UUID renterId = insertVerifiedUser("BOTH");
        UUID vehicleId = insertAvailableVehicle(renterId, totalPrice);
        UUID id = UUID.randomUUID();
        LocalDateTime start = LocalDateTime.now().plusDays(5);
        jdbcTemplate.update("""
                INSERT INTO bookings (id, vehicle_id, renter_id, start_date, end_date,
                                      total_price, status, client_request_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, vehicleId, renterId, start, start.plusDays(1), totalPrice, status, UUID.randomUUID());
        return id;
    }
}
