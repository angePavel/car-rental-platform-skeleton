package com.carrental.platform.payment.adapter.in.web;

import com.carrental.platform.payment.domain.exception.IllegalPaymentStateException;
import com.carrental.platform.payment.domain.exception.PaymentAmountTooLowException;
import com.carrental.platform.payment.domain.exception.PaymentNotFoundException;
import com.carrental.platform.payment.domain.exception.PaymentProviderUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Duration;

/**
 * ⚠️ Ces erreurs peuvent survenir pendant une requête d'un AUTRE module (ex. ouverture du paiement
 * lors de la création d'une réservation) : un @RestControllerAdvice s'applique à toute l'application.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class PaymentExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(PaymentExceptionHandler.class);

    @ExceptionHandler(PaymentNotFoundException.class)
    public ProblemDetail handleNotFound(PaymentNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Paiement introuvable");
        problem.setType(URI.create("https://api.carrental.com/errors/payment-not-found"));
        problem.setProperty("identifier", ex.getIdentifier());
        return problem;
    }

    @ExceptionHandler(IllegalPaymentStateException.class)
    public ProblemDetail handleIllegalState(IllegalPaymentStateException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Opération impossible dans l'état actuel du paiement");
        problem.setType(URI.create("https://api.carrental.com/errors/invalid-payment-state"));
        problem.setProperty("currentStatus", ex.getCurrentStatus());
        return problem;
    }

    @ExceptionHandler(PaymentAmountTooLowException.class)
    public ProblemDetail handleAmountTooLow(PaymentAmountTooLowException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
        problem.setTitle("Montant trop faible");
        problem.setType(URI.create("https://api.carrental.com/errors/payment-amount-too-low"));
        problem.setProperty("minimumAmount", ex.getMinimum().amount());
        problem.setProperty("currency", ex.getMinimum().currency().getCurrencyCode());
        return problem;
    }

    /**
     * 503 : le prestataire est indisponible, le client peut réessayer (délai indicatif dans retryAfterSeconds).
     * Aucun détail technique (le message d'erreur du prestataire est dans les logs).
     */
    @ExceptionHandler(PaymentProviderUnavailableException.class)
    public ProblemDetail handleProviderUnavailable(PaymentProviderUnavailableException ex) {
        log.error(ex.getMessage(), ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Le service de paiement est momentanément indisponible. Réessayez dans quelques instants.");
        problem.setTitle("Paiement indisponible");
        problem.setType(URI.create("https://api.carrental.com/errors/payment-provider-unavailable"));
        problem.setProperty("retryAfterSeconds", Duration.ofSeconds(30).toSeconds());
        return problem;
    }
}
