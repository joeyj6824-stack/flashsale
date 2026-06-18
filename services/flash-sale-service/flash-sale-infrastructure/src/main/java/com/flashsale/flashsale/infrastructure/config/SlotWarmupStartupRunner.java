package com.flashsale.flashsale.infrastructure.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SlotWarmupStartupRunner {

    private final SlotWarmupScheduler slotWarmupScheduler;

    public SlotWarmupStartupRunner(SlotWarmupScheduler slotWarmupScheduler) {
        this.slotWarmupScheduler = slotWarmupScheduler;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmupOnStartup() {
        slotWarmupScheduler.runWarmup("startup");
    }
}
