package com.carrental.platform.booking.adapter.in.web;

import com.carrental.platform.booking.domain.exception.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class BookingExceptionHandler {

    @ExceptionHandler(BookingNotFoundException.class)
    public ProblemDetail handleNotFound(BookingNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Réservation introuvable");
        problem.setType(URI.create("https://api.carrental.com/errors/booking-not-found"));
        problem.setProperty("bookingId", ex.getBookingId());
        return problem;
    }

    @ExceptionHandler(InvalidBookingDatesException.class)
    public ProblemDetail handleInvalidDates(InvalidBookingDatesException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Dates de réservation invalides");
        problem.setType(URI.create("https://api.carrental.com/errors/invalid-booking-dates"));
        return problem;
    }

    @ExceptionHandler(InvalidBookingStateException.class)
    public ProblemDetail handleInvalidState(InvalidBookingStateException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Action impossible dans l'état actuel de la réservation");
        problem.setType(URI.create("https://api.carrental.com/errors/invalid-booking-state"));
        problem.setProperty("bookingId", ex.getBookingId());
        problem.setProperty("currentStatus", ex.getCurrentStatus());
        return problem;
    }

    @ExceptionHandler(BookingPaymentFailedException.class)
    public ProblemDetail handlePaymentFailed(BookingPaymentFailedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Paiement non débité : réservation annulée");
        problem.setType(URI.create("https://api.carrental.com/errors/booking-payment-failed"));
        problem.setProperty("bookingId", ex.getBookingId());
        return problem;
    }

    @ExceptionHandler(VehicleNotAvailableException.class)
    public ProblemDetail handleVehicleNotAvailable(VehicleNotAvailableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Véhicule non disponible");
        problem.setType(URI.create("https://api.carrental.com/errors/vehicle-not-available"));
        problem.setProperty("vehicleId", ex.getVehicleId());
        problem.setProperty("startDate", ex.getStartDate());
        problem.setProperty("endDate", ex.getEndDate());
        return problem;
    }

    @ExceptionHandler(RenterCannotRentException.class)
    public ProblemDetail handleRenterCannotRent(RenterCannotRentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage()
        );
        problem.setTitle("Locataire non autorisé");
        problem.setType(URI.create("https://api.carrental.com/errors/renter-cannot-rent"));
        problem.setProperty("renterId", ex.getRenterId());
        return problem;
    }

    @ExceptionHandler(IdempotencyKeyReusedException.class)
    public ProblemDetail handleIdempotencyKeyReused(IdempotencyKeyReusedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
        problem.setTitle("clientRequestId déjà utilisé");
        problem.setType(URI.create("https://api.carrental.com/errors/idempotency-key-reused"));
        problem.setProperty("clientRequestId", ex.getClientRequestId());
        problem.setProperty("existingBookingId", ex.getExistingBookingId());
        return problem;
    }

    @ExceptionHandler(DuplicateBookingRequestException.class)
    public ProblemDetail handleDuplicate(DuplicateBookingRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Requête en doublon");
        problem.setType(URI.create("https://api.carrental.com/errors/duplicate-booking-request"));
        problem.setProperty("clientRequestId", ex.getClientRequestId());
        problem.setProperty("existingBookingId", ex.getExistingBookingId());
        return problem;
    }
}