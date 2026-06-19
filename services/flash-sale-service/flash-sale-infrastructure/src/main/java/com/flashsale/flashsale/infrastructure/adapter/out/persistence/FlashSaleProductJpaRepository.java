package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FlashSaleProductJpaRepository extends JpaRepository<FlashSaleProductJpaEntity, UUID> {

    List<FlashSaleProductJpaEntity> findByFlashSaleId(UUID flashSaleId);

    @Modifying
    @Query("""
            UPDATE FlashSaleProductJpaEntity f
            SET f.availableQuantity = f.availableQuantity - :quantity
            WHERE f.id = :id AND f.availableQuantity >= :quantity
            """)
    int decrementAvailableQuantity(@Param("id") UUID id, @Param("quantity") int quantity);
}
