package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserBalanceJpaRepository extends JpaRepository<UserBalanceJpaEntity, UUID> {
}
