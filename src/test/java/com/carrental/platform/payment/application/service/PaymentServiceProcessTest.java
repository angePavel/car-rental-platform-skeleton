package com.carrental.platform.payment.application.service;

import com.carrental.platform.booking.application.service.fake.FakeEventPublisher;
import com.carrental.platform.payment.application.port.in.ProcessPaymentCommand;
import com.carrental.platform.payment.application.service.fake.*;
import com.carrental.platform.payment.domain.event.PaymentFailedEvent;
import com.carrental.platform.payment.domain.event.PaymentSucceededEvent;
import com.carrental.platform.payment.domain.exception.BookingNotPayableException;
import com.carrental.platform.payment.domain.model.Payment;
import com.carrental.platform.payment.domain.model.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PaymentService - ProcessPaymentUseCase")
class PaymentServiceProcessTest {

    private FakePaymentRepository paymentRepository;
    private FakeBookingLookup bookingLookup;
    private FakePaymentProcessor paymentProcessor;
    private FakeEventPublisher eventPublisher;
    private PaymentService paymentService;

    private UUID validBookingId;
    private UUID validRenterId;

    @BeforeEach
    void setUp() {
        paymentRepository = new FakePaymentRepository();
        bookingLookup = new FakeBookingLookup();
        paymentProcessor = new FakePaymentProcessor();
        eventPublisher = new FakeEventPublisher();
        paymentService = new PaymentService(
                paymentRepository, bookingLookup, paymentProcessor, eventPublisher
        );

        validBookingId = UUID.randomUUID();
        validRenterId = UUID.randomUUID();
        bookingLookup.registerPayableBooking(validBookingId, new BigDecimal("100.00"), validRenterId);
    }

    @Nested
    @DisplayName("Paiement réussi")
    class SuccessfulPayment {

        @Test
        @DisplayName("Doit créer un Payment SUCCESS avec transactionId")
        void should_create_successful_payment() {
            paymentProcessor.willSucceed("TXN-ABC123");

            Payment result = paymentService.processPayment(
                    new ProcessPaymentCommand(validBookingId, "EUR")
            );

            assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
            assertThat(result.transactionId()).isEqualTo("TXN-ABC123");
            assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("100.00"));
        }

        @Test
        @DisplayName("Doit publier PaymentSucceededEvent")
        void should_publish_succeeded_event() {
            paymentProcessor.willSucceed("TXN-ABC123");

            paymentService.processPayment(new ProcessPaymentCommand(validBookingId, "EUR"));

            assertThat(eventPublisher.hasPublishedEventOfType(PaymentSucceededEvent.class)).isTrue();
        }
    }

    @Nested
    @DisplayName("Idempotence")
    class Idempotency {

        @Test
        @DisplayName("Doit renvoyer le paiement existant si on rejoue la même commande")
        void should_return_existing_payment() {
            paymentProcessor.willSucceed("TXN-ABC123");

            Payment first = paymentService.processPayment(new ProcessPaymentCommand(validBookingId, "EUR"));
            Payment second = paymentService.processPayment(new ProcessPaymentCommand(validBookingId, "EUR"));

            assertThat(second.id()).isEqualTo(first.id());
            assertThat(paymentRepository.findAll()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Paiement échoué")
    class FailedPayment {

        @Test
        @DisplayName("Doit créer un Payment FAILED et publier PaymentFailedEvent")
        void should_create_failed_payment_and_publish_event() {
            paymentProcessor.willFail("Carte expirée");

            Payment result = paymentService.processPayment(
                    new ProcessPaymentCommand(validBookingId, "EUR")
            );

            assertThat(result.status()).isEqualTo(PaymentStatus.FAILED);
            assertThat(eventPublisher.hasPublishedEventOfType(PaymentFailedEvent.class)).isTrue();
        }
    }

    @Nested
    @DisplayName("Réservation non payable")
    class BookingNotPayable {

        @Test
        @DisplayName("Doit lever BookingNotPayableException")
        void should_throw_when_booking_not_payable() {
            UUID notPayableBookingId = UUID.randomUUID();
            bookingLookup.registerNotPayableBooking(
                    notPayableBookingId, new BigDecimal("50.00"), validRenterId
            );

            assertThatThrownBy(() -> paymentService.processPayment(
                    new ProcessPaymentCommand(notPayableBookingId, "EUR")
            ))
                    .isInstanceOf(BookingNotPayableException.class);
        }

        @Test
        @DisplayName("Doit lever BookingNotPayableException pour une réservation inconnue")
        void should_throw_when_booking_unknown() {
            assertThatThrownBy(() -> paymentService.processPayment(
                    new ProcessPaymentCommand(UUID.randomUUID(), "EUR")
            ))
                    .isInstanceOf(BookingNotPayableException.class);
        }
    }
}