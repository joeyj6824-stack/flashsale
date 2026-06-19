package com.flashsale.flashsale.infrastructure.adapter.in.messaging;

import com.flashsale.domain.model.MoneyMinorUnits;
import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.domain.model.OrderStatus;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.FlashSaleOrderJpaRepository;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.FlashSaleProductJpaRepository;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.ProcessedEventJpaEntity;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.ProcessedEventJpaRepository;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.ProductJpaRepository;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.UserBalanceJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class InventorySyncService {

    private final ProcessedEventJpaRepository processedEventJpaRepository;
    private final ProductJpaRepository productJpaRepository;
    private final FlashSaleProductJpaRepository flashSaleProductJpaRepository;
    private final UserBalanceJpaRepository userBalanceJpaRepository;
    private final FlashSaleOrderJpaRepository flashSaleOrderJpaRepository;

    public InventorySyncService(
            ProcessedEventJpaRepository processedEventJpaRepository,
            ProductJpaRepository productJpaRepository,
            FlashSaleProductJpaRepository flashSaleProductJpaRepository,
            UserBalanceJpaRepository userBalanceJpaRepository,
            FlashSaleOrderJpaRepository flashSaleOrderJpaRepository) {
        this.processedEventJpaRepository = processedEventJpaRepository;
        this.productJpaRepository = productJpaRepository;
        this.flashSaleProductJpaRepository = flashSaleProductJpaRepository;
        this.userBalanceJpaRepository = userBalanceJpaRepository;
        this.flashSaleOrderJpaRepository = flashSaleOrderJpaRepository;
    }

    @Transactional
    public boolean process(OrderCreatedEvent event) {
        if (processedEventJpaRepository.existsById(event.purchaseId())) {
            return true;
        }

        int inventoryUpdated = productJpaRepository.decrementGlobalQuantity(event.itemId(), event.quantity());
        if (inventoryUpdated == 0) {
            throw new InventorySyncException("insufficient global inventory for item " + event.itemId());
        }

        int slotInventoryUpdated = flashSaleProductJpaRepository.decrementAvailableQuantity(
                event.flashSaleProductId(),
                event.quantity());
        if (slotInventoryUpdated == 0) {
            throw new InventorySyncException(
                    "insufficient flash sale inventory for item " + event.flashSaleProductId());
        }

        int balanceUpdated = userBalanceJpaRepository.deductBalance(
                event.userId(),
                MoneyMinorUnits.fromMinorUnits(event.priceMinor()));
        if (balanceUpdated == 0) {
            throw new InventorySyncException("insufficient balance for user " + event.userId());
        }

        processedEventJpaRepository.save(new ProcessedEventJpaEntity(
                event.purchaseId(),
                event.itemId(),
                event.userId(),
                event.quantity(),
                event.priceMinor(),
                Instant.now()));
        flashSaleOrderJpaRepository.updateStatus(event.purchaseId(), OrderStatus.COMPLETED.name());
        return true;
    }

    public static class InventorySyncException extends RuntimeException {
        public InventorySyncException(String message) {
            super(message);
        }
    }
}
