package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductJpaEntity, UUID> {

    @Modifying
    @Query("""
            UPDATE ProductJpaEntity p
            SET p.globalQuantity = p.globalQuantity - :quantity
            WHERE p.id = :productId AND p.globalQuantity >= :quantity
            """)
    int decrementGlobalQuantity(@Param("productId") UUID productId, @Param("quantity") int quantity);
}
