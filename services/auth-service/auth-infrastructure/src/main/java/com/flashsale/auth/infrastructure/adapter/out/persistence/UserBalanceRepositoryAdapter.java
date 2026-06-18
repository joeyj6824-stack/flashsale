package com.flashsale.auth.infrastructure.adapter.out.persistence;

import com.flashsale.auth.application.port.out.UserBalanceRepositoryPort;
import com.flashsale.auth.domain.model.UserBalance;
import com.flashsale.domain.model.UserId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class UserBalanceRepositoryAdapter implements UserBalanceRepositoryPort {

    private final UserBalanceJpaRepository userBalanceJpaRepository;

    public UserBalanceRepositoryAdapter(UserBalanceJpaRepository userBalanceJpaRepository) {
        this.userBalanceJpaRepository = userBalanceJpaRepository;
    }

    @Override
    public UserBalance increment(UserId userId, BigDecimal amount, String currency) {
        UserBalanceJpaEntity entity = userBalanceJpaRepository.findById(userId.value())
                .orElseGet(() -> createEntity(userId, currency));
        if (!currency.equals(entity.getCurrency())) {
            throw new IllegalStateException("currency mismatch for user balance");
        }
        entity.setBalance(entity.getBalance().add(amount));
        UserBalanceJpaEntity saved = userBalanceJpaRepository.save(entity);
        return UserBalance.of(UserId.of(saved.getUserId()), saved.getBalance(), saved.getCurrency());
    }

    private UserBalanceJpaEntity createEntity(UserId userId, String currency) {
        UserBalanceJpaEntity entity = new UserBalanceJpaEntity();
        entity.setUserId(userId.value());
        entity.setBalance(BigDecimal.ZERO);
        entity.setCurrency(currency);
        return entity;
    }
}
