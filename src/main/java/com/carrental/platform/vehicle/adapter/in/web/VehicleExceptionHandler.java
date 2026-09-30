package com.carrental.platform.vehicle.adapter.in.web;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import com.carrental.platform.vehicle.domain.exception.InvalidOwnerException;
import com.carrental.platform.vehicle.domain.exception.LicensePlateAlreadyUsedException;
import com.carrental.platform.vehicle.domain.exception.VehicleNotFoundException;
import com.carrental.platform.vehicle.domain.exception.VehicleValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

/**
 * Gestionnaire d'exceptions SPÉCIFIQUES au module vehicle.
 *Chaque module gère SES exceptions pour rester isolé.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class VehicleExceptionHandler {

    @ExceptionHandler(VehicleNotFoundException.class)
    public ProblemDetail handleVehicleNotFound(VehicleNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, ex.getMessage()
        );
        problem.setTitle("Véhicule introuvable");
        problem.setType(URI.create("https://api.carrental.com/errors/vehicle-not-found"));
        problem.setProperty("vehicleId", ex.getVehicleId());
        return problem;
    }

    @ExceptionHandler(LicensePlateAlreadyUsedException.class)
    public ProblemDetail handleLicensePlateAlreadyUsed(LicensePlateAlreadyUsedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, ex.getMessage()
        );
        problem.setTitle("Plaque d'immatriculation déjà enregistrée");
        problem.setType(URI.create("https://api.carrental.com/errors/license-plate-already-used"));
        problem.setProperty("licensePlate", ex.getLicensePlate());
        return problem;
    }

    @ExceptionHandler(InvalidOwnerException.class)
    public ProblemDetail handleInvalidOwner(InvalidOwnerException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage()    // ← 422
        );
        problem.setTitle("Propriétaire invalide");
        problem.setType(URI.create("https://api.carrental.com/errors/invalid-owner"));
        problem.setProperty("ownerId", ex.getOwnerId());
        return problem;
    }

    @ExceptionHandler(VehicleValidationException.class)
    public ProblemDetail handleVehicleValidation(VehicleValidationException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, ex.getMessage()
        );
        problem.setTitle("Validation du véhicule échouée");
        problem.setType(URI.create("https://api.carrental.com/errors/vehicle-validation"));
        return problem;
    }
}