package com.carrental.platform.payment.application.port.in;

import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;

import java.util.Optional;
import java.util.UUID;

/**
 * Lecture des paiements, pour l'API REST du module (le modèle Payment n'est pas exposé
 * aux autres modules).
 */
public interface PaymentQueryUseCase {

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByReference(UUID reference);

    PageResult<Payment> findAll(PageQuery query);
}
