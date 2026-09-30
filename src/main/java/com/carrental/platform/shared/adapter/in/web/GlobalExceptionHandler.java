package com.carrental.platform.shared.adapter.in.web;

import com.carrental.platform.shared.domain.exception.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire global d'exceptions GÉNÉRIQUES (non métier-spécifiques).
 *
 * ⚠️ Ce handler vit dans shared et ne dépend d'AUCUN module métier.
 * Il ne gère que :
 *   - les erreurs de validation (Jakarta Validation)
 *   - le fallback générique DomainException
 *
 * Chaque module métier (user, booking...) a son propre handler pour SES
 * exceptions spécifiques, afin de respecter l'isolation modulaire.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 400 Bad Request : erreurs de validation (Bean Validation).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationErrors(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "La requête contient des erreurs de validation"
        );
        problem.setTitle("Erreur de validation");

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage())
        );
        problem.setProperty("errors", fieldErrors);
        return problem;
    }

    /**
     * 500 Internal Server Error : fallback pour toute DomainException non gérée ailleurs.
     */
    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleGenericDomainException(DomainException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage()
        );
        problem.setTitle("Erreur métier");
        return problem;
    }
}