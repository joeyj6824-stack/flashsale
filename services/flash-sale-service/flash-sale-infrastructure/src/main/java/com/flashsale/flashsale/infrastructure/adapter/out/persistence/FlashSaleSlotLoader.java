package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import com.flashsale.flashsale.application.dto.FlashSaleProductView;
import com.flashsale.flashsale.application.dto.FlashSaleSlotView;
import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class FlashSaleSlotLoader {

    private final FlashSaleJpaRepository flashSaleJpaRepository;
    private final FlashSaleProductJpaRepository flashSaleProductJpaRepository;
    private final ProductJpaRepository productJpaRepository;

    public FlashSaleSlotLoader(
            FlashSaleJpaRepository flashSaleJpaRepository,
            FlashSaleProductJpaRepository flashSaleProductJpaRepository,
            ProductJpaRepository productJpaRepository) {
        this.flashSaleJpaRepository = flashSaleJpaRepository;
        this.flashSaleProductJpaRepository = flashSaleProductJpaRepository;
        this.productJpaRepository = productJpaRepository;
    }

    public Optional<FlashSaleSlotView> loadActiveSlot(Instant now) {
        return flashSaleJpaRepository.findActiveAt(now).map(this::toView);
    }

    private FlashSaleSlotView toView(FlashSaleJpaEntity slot) {
        List<FlashSaleProductView> products = new ArrayList<>();
        for (FlashSaleProductJpaEntity item : flashSaleProductJpaRepository.findByFlashSaleId(slot.getId())) {
            String productName = productJpaRepository.findById(item.getProductId())
                    .map(ProductJpaEntity::getName)
                    .orElse("unknown");
            products.add(new FlashSaleProductView(
                    item.getId(),
                    ProductId.of(item.getProductId()),
                    productName,
                    item.getSalePrice(),
                    item.getOriginalQuantity(),
                    toMinorUnits(item.getSalePrice())));
        }
        return new FlashSaleSlotView(
                FlashSaleId.of(slot.getId()),
                slot.getName(),
                slot.getStartTime(),
                slot.getEndTime(),
                products);
    }

    public static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
