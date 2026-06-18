package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.application.dto.OrderCreatedEvent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxPort {

    List<OutboxMessage> findPending(int limit);

    boolean markPublishedIfPending(UUID purchaseId, Instant publishedAt);

    void markCompleted(UUID purchaseId, Instant completedAt);

    void markFailed(UUID purchaseId, Instant completedAt);

    boolean markFailedIfPublished(UUID purchaseId, Instant completedAt);

    void revertToPending(UUID purchaseId);

    Optional<OrderCreatedEvent> findEventByPurchaseId(UUID purchaseId);

    record OutboxMessage(UUID purchaseId, OrderCreatedEvent event) {
    }
}
