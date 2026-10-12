package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.domain.event.PaymentCancellationReason;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * ⚠️ Aucune clé étrangère vers une autre table métier : payment ne connaît que
 * {@code referenceId}, un identifiant opaque. Le découplage des modules vaut aussi en base.
 */
@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID referenceId;

    @Column(nullable = false)
    private UUID payerId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PaymentCancellationReason cancellationReason;

    @Column(precision = 10, scale = 2)
    private BigDecimal refundedAmount;

    @Column(unique = true)
    private String providerSessionId;

    @Column(unique = true)
    private String providerPaymentId;

    private String providerRefundId;

    @Column(length = 2048)
    private String checkoutUrl;

    private Instant expiresAt;

    @Column(nullable = false)
    private Instant createdAt;

    // Optimistic Locking : deux mises à jour concurrentes → la seconde échoue
    @Version
    private Long version;
}
