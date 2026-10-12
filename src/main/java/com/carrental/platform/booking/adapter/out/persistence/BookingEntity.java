package com.carrental.platform.booking.adapter.out.persistence;

import com.carrental.platform.booking.domain.model.BookingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "idx_booking_vehicle_dates", columnList = "vehicleId, startDate, endDate"),
        @Index(name = "idx_booking_renter", columnList = "renterId"),
        @Index(name = "idx_booking_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    private UUID vehicleId;
    private UUID renterId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private BigDecimal totalPrice;
    @Enumerated(EnumType.STRING) private BookingStatus status; // AWAITING_PAYMENT, PENDING, CONFIRMED, CANCELLED…
    // ✅ AJOUT : Idempotence - évite les doubles clics
    @Column(unique = true, nullable = false)
    private UUID clientRequestId;
    // Échéances (instants absolus, indépendants du fuseau) : paiement du locataire, confirmation du propriétaire
    private Instant paymentDeadline;
    private Instant confirmationDeadline;
    @Version
    private Long version;
}
