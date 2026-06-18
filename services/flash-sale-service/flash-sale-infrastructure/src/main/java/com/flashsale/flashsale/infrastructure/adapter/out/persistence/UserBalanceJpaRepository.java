package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface UserBalanceJpaRepository extends JpaRepository<UserBalanceJpaEntity, UUID> {

    @Modifying
    @Query("""
            UPDATE UserBalanceJpaEntity u
            SET u.balance = u.balance - :amount
            WHERE u.userId = :userId AND u.balance >= :amount
            """)
    int deductBalance(@Param("userId") UUID userId, @Param("amount") BigDecimal amount);
}
