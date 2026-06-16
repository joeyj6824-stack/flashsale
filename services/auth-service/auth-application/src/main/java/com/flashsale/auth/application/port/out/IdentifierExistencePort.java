package com.flashsale.auth.application.port.out;

import com.flashsale.auth.domain.model.Identifier;

public interface IdentifierExistencePort {

    boolean exists(Identifier identifier);

    void markRegistered(Identifier identifier);
}
