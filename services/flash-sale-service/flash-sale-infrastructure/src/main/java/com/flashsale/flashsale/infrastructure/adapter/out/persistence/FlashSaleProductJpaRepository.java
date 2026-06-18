package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FlashSaleProductJpaRepository extends JpaRepository<FlashSaleProductJpaEntity, UUID> {

    List<FlashSaleProductJpaEntity> findByFlashSaleId(UUID flashSaleId);
}
