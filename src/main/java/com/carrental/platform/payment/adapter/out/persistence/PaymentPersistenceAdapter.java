package com.carrental.platform.payment.adapter.out.persistence;

import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.model.Payment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class PaymentPersistenceAdapter implements PaymentRepositoryPort {

    private final PaymentJpaRepository jpaRepository;
    private final PaymentPersistenceMapper mapper;

    public PaymentPersistenceAdapter(PaymentJpaRepository jpaRepository,
                                     PaymentPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Payment save(Payment payment) {
        PaymentEntity saved = jpaRepository.save(toEntityForSave(payment));
        return mapper.toDomain(saved);
    }

    /**
     * ⚠️ Le domaine ne porte pas la version (@Version) de l'entité.
     * Pour une MISE À JOUR, on ne peut donc pas reconstruire une entité neuve
     * (id renseigné + version null → Hibernate la rejette comme "detached").
     * On recharge l'entité gérée, qui connaît sa version, et on y recopie
     * l'état du domaine : Hibernate incrémente la version au flush.
     */
    private PaymentEntity toEntityForSave(Payment payment) {
        if (payment.id() == null) {
            return mapper.toEntity(payment);   // création
        }
        PaymentEntity existing = jpaRepository.findById(payment.id())
                .orElseThrow(() -> new IllegalStateException(
                        "Impossible de mettre à jour le paiement inexistant " + payment.id()));
        mapper.updateEntity(existing, payment);
        return existing;
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByBookingId(UUID bookingId) {
        return jpaRepository.findByBookingId(bookingId).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return jpaRepository.findByIdempotencyKey(idempotencyKey).map(mapper::toDomain);
    }

    @Override
    public List<Payment> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) return false;
        jpaRepository.deleteById(id);
        return true;
    }
}