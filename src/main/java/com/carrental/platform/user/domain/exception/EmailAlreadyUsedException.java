package com.carrental.platform.user.domain.exception;


import com.carrental.platform.shared.domain.exception.DomainException;
import lombok.Getter;

@Getter
public class EmailAlreadyUsedException extends DomainException {

    private final String email;

    public EmailAlreadyUsedException(String email) {
        super("L'email '" + email + "' est déjà utilisé par un autre compte");
        this.email = email;
    }

}
