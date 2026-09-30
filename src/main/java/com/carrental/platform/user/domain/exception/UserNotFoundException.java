package com.carrental.platform.user.domain.exception;


import com.carrental.platform.shared.domain.exception.DomainException;
import lombok.Getter;

import java.util.UUID;

@Getter
public class UserNotFoundException extends DomainException {

    private final UUID userId;

    public UserNotFoundException(UUID userId) {
        super("Aucun utilisateur trouvé avec l'ID : " + userId);
        this.userId = userId;
    }

}
