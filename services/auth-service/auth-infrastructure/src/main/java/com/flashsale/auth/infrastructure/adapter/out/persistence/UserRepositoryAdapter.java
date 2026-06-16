package com.flashsale.auth.infrastructure.adapter.out.persistence;

import com.flashsale.auth.application.port.out.UserRepositoryPort;
import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.User;
import com.flashsale.auth.domain.model.UserId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository userJpaRepository;

    public UserRepositoryAdapter(UserJpaRepository userJpaRepository) {
        this.userJpaRepository = userJpaRepository;
    }

    @Override
    public User save(User user) {
        UserJpaEntity saved = userJpaRepository.save(UserMapper.toEntity(user));
        return UserMapper.toDomain(saved);
    }

    @Override
    public Optional<User> findById(UserId id) {
        return userJpaRepository.findById(id.value()).map(UserMapper::toDomain);
    }

    @Override
    public Optional<User> findByIdentifier(Identifier identifier) {
        Optional<UserJpaEntity> entity = identifier.isEmail()
                ? userJpaRepository.findByEmail(identifier.value())
                : userJpaRepository.findByPhone(identifier.value());
        return entity.map(UserMapper::toDomain);
    }

    @Override
    public boolean existsByIdentifier(Identifier identifier) {
        return identifier.isEmail()
                ? userJpaRepository.existsByEmail(identifier.value())
                : userJpaRepository.existsByPhone(identifier.value());
    }
}
