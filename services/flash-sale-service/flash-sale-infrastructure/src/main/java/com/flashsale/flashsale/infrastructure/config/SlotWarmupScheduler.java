package com.flashsale.flashsale.infrastructure.config;

import com.flashsale.flashsale.application.dto.FlashSaleSlotView;
import com.flashsale.flashsale.infrastructure.adapter.out.cache.GuavaFlashSaleConfigAdapter;
import com.flashsale.flashsale.infrastructure.adapter.out.cache.RedisSlotWarmupAdapter;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.FlashSaleSlotLoader;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
@EnableScheduling
public class SlotWarmupScheduler {

    private final FlashSaleSlotLoader flashSaleSlotLoader;
    private final RedisSlotWarmupAdapter redisSlotWarmupAdapter;
    private final GuavaFlashSaleConfigAdapter guavaFlashSaleConfigAdapter;

    public SlotWarmupScheduler(
            FlashSaleSlotLoader flashSaleSlotLoader,
            RedisSlotWarmupAdapter redisSlotWarmupAdapter,
            GuavaFlashSaleConfigAdapter guavaFlashSaleConfigAdapter) {
        this.flashSaleSlotLoader = flashSaleSlotLoader;
        this.redisSlotWarmupAdapter = redisSlotWarmupAdapter;
        this.guavaFlashSaleConfigAdapter = guavaFlashSaleConfigAdapter;
    }

    @Scheduled(fixedDelayString = "${flash-sale.warmup.interval-ms:30000}")
    public void warmupActiveSlot() {
        Optional<FlashSaleSlotView> slot = flashSaleSlotLoader.loadActiveSlot(Instant.now());
        if (slot.isEmpty()) {
            return;
        }
        if (redisSlotWarmupAdapter.warmupIfNeeded(slot.get())) {
            guavaFlashSaleConfigAdapter.invalidate();
        }
    }
}
