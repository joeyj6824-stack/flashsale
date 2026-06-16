package com.flashsale.auth.application.port.out;

import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.User;
import com.flashsale.auth.domain.model.UserId;

import java.util.Optional;

public interface UserRepositoryPort {

    User save(User user);

    Optional<User> findById(UserId id);

    Optional<User> findByIdentifier(Identifier identifier);

    boolean existsByIdentifier(Identifier identifier);
}
