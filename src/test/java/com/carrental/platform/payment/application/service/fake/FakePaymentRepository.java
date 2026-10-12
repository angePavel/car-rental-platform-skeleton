package com.carrental.platform.payment.application.service.fake;

import com.carrental.platform.FakePages;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class FakePaymentRepository implements PaymentRepositoryPort {

    private final Map<UUID, Payment> storage = new HashMap<>();

    @Override
    public Payment save(Payment payment) {
        UUID id = payment.id() != null ? payment.id() : UUID.randomUUID();
        Payment saved = new Payment(id, payment.reference(), payment.payerId(), payment.amount(), payment.status(),
                payment.cancellationReason(), payment.refundedAmount(), payment.providerSessionId(),
                payment.providerPaymentId(), payment.providerRefundId(), payment.checkoutUrl(),
                payment.expiresAt(), payment.createdAt());
        storage.put(id, saved);
        return saved;
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<Payment> findByReference(UUID reference) {
        return find(p -> p.reference().equals(reference));
    }

    @Override
    public Optional<Payment> findByProviderSessionId(String providerSessionId) {
        return find(p -> Objects.equals(p.providerSessionId(), providerSessionId));
    }

    @Override
    public Optional<Payment> findByProviderPaymentId(String providerPaymentId) {
        return find(p -> Objects.equals(p.providerPaymentId(), providerPaymentId));
    }

    @Override
    public PageResult<Payment> findAll(PageQuery query) {
        return FakePages.slice(findAll(), query);
    }

    @Override
    public List<Payment> findStale(Set<PaymentStatus> statuses, Instant createdBefore, int limit) {
        return storage.values().stream()
                .filter(p -> statuses.contains(p.status()))
                .filter(p -> p.createdAt().isBefore(createdBefore))
                .sorted(Comparator.comparing(Payment::createdAt))
                .limit(limit)
                .toList();
    }

    /** Toutes les données, pour les assertions des tests (hors port). */
    public List<Payment> findAll() {
        return new ArrayList<>(storage.values());
    }

    public Payment getByReference(UUID reference) {
        return findByReference(reference).orElseThrow();
    }

    private Optional<Payment> find(java.util.function.Predicate<Payment> predicate) {
        return storage.values().stream().filter(predicate).findFirst();
    }
}
