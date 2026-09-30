package com.carrental.platform.user.domain.exception;


import com.carrental.platform.shared.domain.exception.DomainException;
import lombok.Getter;

@Getter
public class UsernameAlreadyUsedException extends DomainException {

    private final String username;

    public UsernameAlreadyUsedException(String username) {
        super("Le nom d'utilisateur '" + username + "' est déjà pris");
        this.username = username;
    }

}