package com.flashsale.flashsale.infrastructure.adapter.in.messaging;

import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.application.port.out.OutboxPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class OrderCreatedHandler {

    private final InventorySyncService inventorySyncService;
    private final OutboxPort outboxPort;

    public OrderCreatedHandler(InventorySyncService inventorySyncService, OutboxPort outboxPort) {
        this.inventorySyncService = inventorySyncService;
        this.outboxPort = outboxPort;
    }

    @Transactional
    public void handle(OrderCreatedEvent event) {
        inventorySyncService.process(event);
        outboxPort.markCompleted(event.purchaseId(), Instant.now());
    }
}
