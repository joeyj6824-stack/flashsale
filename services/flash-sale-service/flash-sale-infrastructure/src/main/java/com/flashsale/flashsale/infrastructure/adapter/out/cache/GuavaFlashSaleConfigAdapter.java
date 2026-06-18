package com.flashsale.flashsale.infrastructure.adapter.out.cache;

import com.flashsale.flashsale.application.dto.FlashSaleSlotView;
import com.flashsale.flashsale.application.port.out.FlashSaleConfigPort;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.FlashSaleSlotLoader;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Component
public class GuavaFlashSaleConfigAdapter implements FlashSaleConfigPort {

    private static final String ACTIVE_KEY = "active";

    private final LoadingCache<String, Optional<FlashSaleSlotView>> cache;

    public GuavaFlashSaleConfigAdapter(FlashSaleSlotLoader flashSaleSlotLoader) {
        this.cache = CacheBuilder.newBuilder()
                .refreshAfterWrite(30, TimeUnit.SECONDS)
                .maximumSize(10)
                .build(new CacheLoader<>() {
                    @Override
                    public Optional<FlashSaleSlotView> load(String key) {
                        return flashSaleSlotLoader.loadActiveSlot(Instant.now());
                    }
                });
    }

    @Override
    public Optional<FlashSaleSlotView> getActiveSlot() {
        try {
            return cache.get(ACTIVE_KEY);
        } catch (ExecutionException exception) {
            throw new IllegalStateException("failed to load active flash sale slot", exception);
        }
    }

    public void invalidate() {
        cache.invalidate(ACTIVE_KEY);
    }
}
