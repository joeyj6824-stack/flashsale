package com.flashsale.flashsale.infrastructure.config;

import com.flashsale.flashsale.application.dto.FlashSaleSlotView;
import com.flashsale.flashsale.infrastructure.adapter.out.cache.GuavaFlashSaleConfigAdapter;
import com.flashsale.flashsale.infrastructure.adapter.out.cache.RedisSlotWarmupAdapter;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.FlashSaleSlotLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class SlotWarmupScheduler {

    private static final Logger log = LoggerFactory.getLogger(SlotWarmupScheduler.class);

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
        runWarmup("scheduled");
    }

    void runWarmup(String trigger) {
        Optional<FlashSaleSlotView> slot = flashSaleSlotLoader.loadActiveSlot(Instant.now());
        if (slot.isEmpty()) {
            log.debug("flash-sale warmup skipped ({}): no active slot", trigger);
            return;
        }
        if (redisSlotWarmupAdapter.warmupIfNeeded(slot.get())) {
            guavaFlashSaleConfigAdapter.invalidate();
            log.info("flash-sale warmup completed ({}) for slot {}", trigger, slot.get().slotId());
            return;
        }
        log.debug("flash-sale warmup skipped ({}): slot {} already warmed", trigger, slot.get().slotId());
    }
}
