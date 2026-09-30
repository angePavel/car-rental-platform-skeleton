package com.carrental.platform.shared.adapter.in.web;

import com.carrental.platform.shared.domain.exception.DomainException;
import com.carrental.platform.shared.domain.exception.InvalidPageQueryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire global d'exceptions GÉNÉRIQUES (non métier-spécifiques).
 *
 * ⚠️ Ce handler vit dans shared et ne dépend d'AUCUN module métier.
 * Chaque module métier (user, booking...) a son propre handler pour SES
 * exceptions spécifiques, afin de respecter l'isolation modulaire.
 * Les handlers des modules passent AVANT celui-ci (@Order(HIGHEST_PRECEDENCE)) :
 * ce handler n'est que le filet de sécurité.
 *
 * ⚠️ Il hérite de ResponseEntityExceptionHandler, qui traduit déjà en ProblemDetail
 * les erreurs standard de Spring MVC (JSON illisible → 400, route inconnue → 404,
 * méthode non supportée → 405…). Sans cet héritage, le filet "Exception → 500"
 * ci-dessous capturerait aussi ces erreurs et les transformerait toutes en 500.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 400 Bad Request : erreurs de validation (Bean Validation).
     * Surcharge de la version par défaut pour détailler les erreurs champ par champ.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "La requête contient des erreurs de validation"
        );
        problem.setTitle("Erreur de validation");
        problem.setType(URI.create("https://api.carrental.com/errors/validation"));

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage())
        );
        problem.setProperty("errors", fieldErrors);
        return ResponseEntity.badRequest().body(problem);
    }

    /**
     * 400 Bad Request : paramètres de pagination invalides (?page=-1, ?size=1000).
     */
    @ExceptionHandler(InvalidPageQueryException.class)
    public ProblemDetail handleInvalidPageQuery(InvalidPageQueryException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Pagination invalide");
        problem.setType(URI.create("https://api.carrental.com/errors/invalid-page-query"));
        return problem;
    }

    /**
     * 409 Conflict : la ressource a été modifiée par une autre requête entre-temps (@Version).
     * Le client peut relire la ressource et rejouer son action.
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        log.info("Conflit de modification concurrente : {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La ressource a été modifiée par une autre requête. Rechargez-la puis réessayez.");
        problem.setTitle("Modification concurrente");
        problem.setType(URI.create("https://api.carrental.com/errors/concurrent-modification"));
        return problem;
    }

    /**
     * 409 Conflict : contrainte de base de données violée et NON traduite par un module.
     * ⚠️ Filet de sécurité : les cas connus (email, plaque, chevauchement…) sont traduits
     * en exceptions métier dans les adapters de persistance. Si on arrive ici, c'est
     * qu'une contrainte n'est pas encore gérée : on le journalise pour la traiter.
     * Le message SQL n'est jamais renvoyé au client (il révélerait le schéma).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Violation de contrainte non traduite par un module", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La requête entre en conflit avec l'état actuel des données.");
        problem.setTitle("Conflit de données");
        problem.setType(URI.create("https://api.carrental.com/errors/data-conflict"));
        return problem;
    }

    /**
     * 422 Unprocessable Content : règle métier violée, sans handler dédié dans son module.
     * Une DomainException est une erreur ATTENDUE (règle métier), jamais une panne serveur :
     * elle ne doit donc pas produire un 500. On journalise pour ajouter le handler manquant.
     */
    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleGenericDomainException(DomainException ex) {
        log.warn("DomainException sans handler dédié : {}", ex.getClass().getName());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage()
        );
        problem.setTitle("Règle métier non respectée");
        problem.setType(URI.create("https://api.carrental.com/errors/business-rule"));
        return problem;
    }

    /**
     * 500 Internal Server Error : tout le reste (bug, base indisponible…).
     * Le détail technique va dans les logs, jamais dans la réponse.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erreur inattendue", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur interne est survenue.");
        problem.setTitle("Erreur interne");
        return problem;
    }
}
