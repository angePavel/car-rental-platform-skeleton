package com.carrental.platform.payment.adapter.in.web;

import com.carrental.platform.payment.adapter.in.web.dto.PaymentResponse;
import com.carrental.platform.payment.application.port.in.PaymentQueryUseCase;
import com.carrental.platform.payment.domain.exception.PaymentNotFoundException;
import com.carrental.platform.payment.domain.model.Payment;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
                .orElseThrow(() -> new PaymentNotFoundException(id));
        return mapper.toResponse(payment);
    }

    @GetMapping(params = "bookingId")
    public PaymentResponse getPaymentByBookingId(@RequestParam UUID bookingId) {
        Payment payment = paymentQueryUseCase.findByBookingId(bookingId)
                .orElseThrow(() -> new PaymentNotFoundException(bookingId));
        return mapper.toResponse(payment);
    }

    @GetMapping
    public List<PaymentResponse> getAllPayments() {
        return paymentQueryUseCase.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}