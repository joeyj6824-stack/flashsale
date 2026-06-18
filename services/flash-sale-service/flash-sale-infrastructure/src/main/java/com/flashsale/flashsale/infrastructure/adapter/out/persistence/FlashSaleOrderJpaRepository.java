package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface FlashSaleOrderJpaRepository extends JpaRepository<FlashSaleOrderJpaEntity, UUID> {

    @Modifying
    @Query("UPDATE FlashSaleOrderJpaEntity o SET o.status = :status WHERE o.id = :orderId")
    void updateStatus(@Param("orderId") UUID orderId, @Param("status") String status);
}
