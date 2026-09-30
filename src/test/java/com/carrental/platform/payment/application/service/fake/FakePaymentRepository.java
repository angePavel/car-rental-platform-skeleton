package com.carrental.platform.payment.application.service.fake;

import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.model.Payment;

import java.util.*;

public class FakePaymentRepository implements PaymentRepositoryPort {

    private final Map<UUID, Payment> storage = new HashMap<>();

    @Override
    public Payment save(Payment payment) {
        UUID id = payment.id() != null ? payment.id() : UUID.randomUUID();
        Payment saved = new Payment(
                id, payment.bookingId(), payment.amount(), payment.currency(),
                payment.status(), payment.transactionId(), payment.idempotencyKey()
        );
        storage.put(id, saved);
        return saved;
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<Payment> findByBookingId(UUID bookingId) {
        return storage.values().stream()
                .filter(p -> p.bookingId().equals(bookingId))
                .findFirst();
    }

    @Override
    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return storage.values().stream()
                .filter(p -> idempotencyKey.equals(p.idempotencyKey()))
                .findFirst();
    }

    @Override
    public List<Payment> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public boolean deleteById(UUID id) {
        return storage.remove(id) != null;
    }

    public void clear() { storage.clear(); }
    public void forceInsert(Payment payment) { storage.put(payment.id(), payment); }
}