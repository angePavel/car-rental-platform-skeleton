package com.carrental.platform.payment.adapter.in.web;

import com.carrental.platform.payment.adapter.in.web.dto.PaymentResponse;
import com.carrental.platform.payment.application.port.in.PaymentQueryUseCase;
import com.carrental.platform.payment.domain.exception.PaymentNotFoundException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.shared.adapter.in.web.PageResponse;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Adapter d'entrée HTTP pour le module payment.
 * ⚠️ Contrôleur VOLONTAIREMENT minimaliste :
 *   - Pas de POST /payments (le paiement est déclenché par BookingConfirmedEvent).
 *   - Pas de POST /refunds (à faire plus tard si besoin).
 *   - Seulement GET pour CONSULTER.
 * C'est la marque d'une API bien pensée : on expose le minimum.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentQueryUseCase paymentQueryUseCase;
    private final PaymentWebMapper mapper;

    public PaymentController(PaymentQueryUseCase paymentQueryUseCase,
                             PaymentWebMapper mapper) {
        this.paymentQueryUseCase = paymentQueryUseCase;
        this.mapper = mapper;
    }

    @GetMapping("/{id}")
    public PaymentResponse getPaymentById(@PathVariable UUID id) {
        Payment payment = paymentQueryUseCase.findById(id)
                .orElseThrow(() -> PaymentNotFoundException.byId(id));
        return mapper.toResponse(payment);
    }

    /**
     * GET /api/payments?reference=xxx — le paiement d'une référence (ex. l'id d'une réservation).
     */
    @GetMapping(params = "reference")
    public PaymentResponse getPaymentByReference(@RequestParam UUID reference) {
        Payment payment = paymentQueryUseCase.findByReference(reference)
                .orElseThrow(() -> PaymentNotFoundException.byReference(reference));
        return mapper.toResponse(payment);
    }

    @GetMapping
    public PageResponse<PaymentResponse> getAllPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageQuery.DEFAULT_SIZE) int size) {
        return PageResponse.from(paymentQueryUseCase.findAll(new PageQuery(page, size)), mapper::toResponse);
    }
}