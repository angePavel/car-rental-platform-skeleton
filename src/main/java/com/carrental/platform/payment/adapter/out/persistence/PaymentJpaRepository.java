package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByReferenceId(UUID referenceId);

    Optional<PaymentEntity> findByProviderSessionId(String providerSessionId);

    Optional<PaymentEntity> findByProviderPaymentId(String providerPaymentId);

    List<PaymentEntity> findByStatusInAndCreatedAtBeforeOrderByCreatedAt(
            Collection<PaymentStatus> statuses, Instant createdBefore, Pageable pageable);
}
