package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface FlashSaleJpaRepository extends JpaRepository<FlashSaleJpaEntity, UUID> {

    @Query("""
            select f from FlashSaleJpaEntity f
            where f.startTime <= :now and f.endTime > :now
            order by f.startTime asc
            """)
    Optional<FlashSaleJpaEntity> findActiveAt(@Param("now") Instant now);
}
