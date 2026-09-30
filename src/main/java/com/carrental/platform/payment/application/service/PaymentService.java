package com.carrental.platform.payment.application.service;

import com.carrental.platform.payment.application.port.in.PaymentQueryUseCase;
import com.carrental.platform.payment.application.port.in.ProcessPaymentCommand;
import com.carrental.platform.payment.application.port.in.ProcessPaymentUseCase;
import com.carrental.platform.payment.application.port.in.RefundPaymentUseCase;
import com.carrental.platform.payment.application.port.out.BookingLookupPort;
import com.carrental.platform.payment.application.port.out.PaymentProcessorPort;
import com.carrental.platform.payment.application.port.out.PaymentRepositoryPort;
import com.carrental.platform.payment.domain.event.PaymentFailedEvent;
import com.carrental.platform.payment.domain.event.PaymentSucceededEvent;
import com.carrental.platform.payment.domain.exception.BookingNotPayableException;
import com.carrental.platform.payment.domain.exception.PaymentFailedException;
import com.carrental.platform.payment.domain.exception.PaymentNotFoundException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.shared.domain.pagination.PageResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService implements ProcessPaymentUseCase, RefundPaymentUseCase, PaymentQueryUseCase {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepositoryPort paymentRepository;
    private final BookingLookupPort bookingLookup;
    private final PaymentProcessorPort paymentProcessor;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentService(PaymentRepositoryPort paymentRepository,
                          BookingLookupPort bookingLookup,
                          PaymentProcessorPort paymentProcessor,
                          ApplicationEventPublisher eventPublisher) {
        this.paymentRepository = paymentRepository;
        this.bookingLookup = bookingLookup;
        this.paymentProcessor = paymentProcessor;
        this.eventPublisher = eventPublisher;
    }

    // ================================================================
    // ProcessPaymentUseCase
    // ================================================================

    @Override
    @Transactional
    public Payment processPayment(ProcessPaymentCommand command) {

        // 1. IDEMPOTENCE : une seule tentative par réservation
        //    Utilisation du bookingId comme clé d'idempotence.
        String idempotencyKey = buildIdempotencyKey(command.bookingId());
        Optional<Payment> existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("💳 Paiement déjà existant pour bookingId={} → renvoi du paiement existant",
                    command.bookingId());
            return existing.get();
        }

        // 2. VALIDATION : la réservation est-elle payable ?
        if (!bookingLookup.isPayable(command.bookingId())) {
            throw new BookingNotPayableException(command.bookingId());
        }

        // 3. Récupérer le montant et le payeur de la réservation
        BigDecimal amount = bookingLookup.getTotalPrice(command.bookingId())
                .orElseThrow(() -> new BookingNotPayableException(command.bookingId()));

        UUID payerId = bookingLookup.getRenterId(command.bookingId())
                .orElseThrow(() -> new BookingNotPayableException(command.bookingId()));

        // 4. Créer le Payment en PENDING (audit)
        Payment payment = new Payment(
                null,
                command.bookingId(),
                amount,
                command.currency(),
                PaymentStatus.PENDING,
                null,               // transactionId assigné après succès
                idempotencyKey
        );
        payment = paymentRepository.save(payment);

        // 5. Traiter le paiement via le PSP
        PaymentProcessorPort.ProcessingResult result =
                paymentProcessor.process(amount, command.currency(), idempotencyKey);

        // 6. Selon le résultat
        if (result.success()) {
            Payment success = payment.markAsSucceeded(result.transactionId());
            Payment saved = paymentRepository.save(success);

            log.info("✅ Paiement réussi pour bookingId={} transactionId={}",
                    command.bookingId(), result.transactionId());

            eventPublisher.publishEvent(new PaymentSucceededEvent(
                    saved.id(),
                    saved.bookingId(),
                    payerId,
                    saved.amount(),
                    saved.currency(),
                    saved.transactionId()
            ));

            return saved;
        } else {
            Payment failed = payment.markAsFailed();
            Payment saved = paymentRepository.save(failed);

            log.warn("❌ Paiement échoué pour bookingId={} raison={}",
                    command.bookingId(), result.errorMessage());

            eventPublisher.publishEvent(new PaymentFailedEvent(
                    saved.id(),
                    saved.bookingId(),
                    payerId,
                    saved.amount(),
                    result.errorMessage()
            ));

            return saved;   // ← on retourne le Payment en FAILED, pas d'exception
        }
    }

    // ================================================================
    // RefundPaymentUseCase
    // ================================================================

    @Override
    @Transactional
    public Payment refundPayment(UUID paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));

        if (!payment.isRefundable()) {
            throw new PaymentFailedException(
                    "Ce paiement ne peut pas être remboursé (statut: " + payment.status() + ")");
        }

        // Dans une vraie implémentation : appel PSP pour refund.
        // Ici on simule un remboursement immédiat.
        Payment refunded = payment.markAsRefunded();
        return paymentRepository.save(refunded);
    }

    // ================================================================
    // PaymentQueryUseCase
    // ================================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findById(UUID id) {
        return paymentRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByBookingId(UUID bookingId) {
        return paymentRepository.findByBookingId(bookingId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Payment> findAll(PageQuery query) {
        return paymentRepository.findAll(query);
    }

    // ================================================================
    // Helpers
    // ================================================================

    /**
     * Clé d'idempotence déterministe : "booking:<uuid>".
     * Garantit qu'une réservation ne peut être payée qu'UNE seule fois.
     */
    private String buildIdempotencyKey(UUID bookingId) {
        return "booking:" + bookingId;
    }
}