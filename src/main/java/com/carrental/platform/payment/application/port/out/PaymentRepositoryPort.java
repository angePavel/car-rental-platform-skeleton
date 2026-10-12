package com.carrental.platform.payment.application.port.out;

import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface PaymentRepositoryPort {

    Payment save(Payment payment);

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByReference(UUID reference);

    Optional<Payment> findByProviderSessionId(String providerSessionId);

    Optional<Payment> findByProviderPaymentId(String providerPaymentId);

    PageResult<Payment> findAll(PageQuery query);

    /**
     * Paiements dans l'un des statuts donnés, créés avant {@code createdBefore} : candidats à la
     * réconciliation (leur état aurait dû évoluer, un webhook a pu être perdu).
     */
    List<Payment> findStale(Set<PaymentStatus> statuses, Instant createdBefore, int limit);
}
