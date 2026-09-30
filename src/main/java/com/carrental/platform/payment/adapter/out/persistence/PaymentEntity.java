package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.domain.model.PaymentStatus;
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
import java.util.UUID;


@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payment_booking", columnList = "bookingId"),
        @Index(name = "idx_payment_transaction", columnList = "transactionId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    private UUID bookingId;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;
    private String currency;
    @Enumerated(EnumType.STRING) private PaymentStatus status; // PENDING, SUCCESS, FAILED, REFUNDED
    // ✅ AJOUT : Idempotence pour les webhooks Stripe
    @Column(unique = true)
    private String idempotencyKey;
    private String transactionId; // ID Stripe par exemple
    // ✅ Optimistic Locking : deux mises à jour concurrentes (ex. double remboursement)
    // → la seconde échoue au lieu d'écraser la première. Colonne déjà créée en V1.
    @Version
    private Long version;
}