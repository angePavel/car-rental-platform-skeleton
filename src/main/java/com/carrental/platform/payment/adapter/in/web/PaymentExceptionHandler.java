package com.carrental.platform.payment.adapter.in.web;

import com.carrental.platform.payment.domain.exception.BookingNotPayableException;
import com.carrental.platform.payment.domain.exception.PaymentFailedException;
import com.carrental.platform.payment.domain.exception.PaymentNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class PaymentExceptionHandler {

    @ExceptionHandler(PaymentNotFoundException.class)
    public ProblemDetail handleNotFound(PaymentNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Paiement introuvable");
        problem.setType(URI.create("https://api.carrental.com/errors/payment-not-found"));
        problem.setProperty("paymentId", ex.getPaymentId());
        return problem;
    }

    @ExceptionHandler(BookingNotPayableException.class)
    public ProblemDetail handleBookingNotPayable(BookingNotPayableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage()
        );
        problem.setTitle("Réservation non payable");
        problem.setType(URI.create("https://api.carrental.com/errors/booking-not-payable"));
        problem.setProperty("bookingId", ex.getBookingId());
        return problem;
    }

    @ExceptionHandler(PaymentFailedException.class)
    public ProblemDetail handlePaymentFailed(PaymentFailedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.PAYMENT_REQUIRED, ex.getMessage()    // ← 402
        );
        problem.setTitle("Paiement échoué");
        problem.setType(URI.create("https://api.carrental.com/errors/payment-failed"));
        return problem;
    }
}