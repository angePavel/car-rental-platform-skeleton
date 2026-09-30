package com.carrental.platform.user.adapter.in.web.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import com.carrental.platform.user.domain.exception.EmailAlreadyUsedException;
import com.carrental.platform.user.domain.exception.UserNotFoundException;
import com.carrental.platform.user.domain.exception.UsernameAlreadyUsedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

/**
 * Gestionnaire d'exceptions SPÉCIFIQUES au module user.
 * ⚠️ Ce handler vit DANS le module user.
 * Il connaît ses propres exceptions, et shared n'a pas besoin de les connaître.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class UserExceptionHandler {

    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ProblemDetail handleEmailAlreadyUsed(EmailAlreadyUsedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, ex.getMessage()
        );
        problem.setTitle("Email déjà utilisé");
        problem.setType(URI.create("https://api.carrental.com/errors/email-already-used"));
        problem.setProperty("email", ex.getEmail());
        return problem;
    }

    @ExceptionHandler(UsernameAlreadyUsedException.class)
    public ProblemDetail handleUsernameAlreadyUsed(UsernameAlreadyUsedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, ex.getMessage()
        );
        problem.setTitle("Username déjà pris");
        problem.setType(URI.create("https://api.carrental.com/errors/username-already-used"));
        problem.setProperty("username", ex.getUsername());
        return problem;
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, ex.getMessage()
        );
        problem.setTitle("Utilisateur introuvable");
        problem.setType(URI.create("https://api.carrental.com/errors/user-not-found"));
        problem.setProperty("userId", ex.getUserId());
        return problem;
    }
}