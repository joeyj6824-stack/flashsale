package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.application.port.out.OutboxPort;
import com.flashsale.flashsale.domain.model.OutboxStatus;
import com.flashsale.flashsale.infrastructure.adapter.out.messaging.OrderCreatedEventCodec;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class OutboxRepositoryAdapter implements OutboxPort {

    private final PurchaseOutboxJpaRepository purchaseOutboxJpaRepository;
    private final OrderCreatedEventCodec orderCreatedEventCodec;

    public OutboxRepositoryAdapter(
            PurchaseOutboxJpaRepository purchaseOutboxJpaRepository,
            OrderCreatedEventCodec orderCreatedEventCodec) {
        this.purchaseOutboxJpaRepository = purchaseOutboxJpaRepository;
        this.orderCreatedEventCodec = orderCreatedEventCodec;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxMessage> findPending(int limit) {
        List<PurchaseOutboxJpaEntity> rows = purchaseOutboxJpaRepository.findTop50ByStatusOrderByCreatedAtAsc(
                OutboxStatus.PENDING.name());
        List<OutboxMessage> messages = new ArrayList<>();
        for (PurchaseOutboxJpaEntity row : rows) {
            if (messages.size() >= limit) {
                break;
            }
            messages.add(new OutboxMessage(row.getPurchaseId(), orderCreatedEventCodec.decode(row.getPayload())));
        }
        return messages;
    }

    @Override
    @Transactional
    public boolean markPublishedIfPending(UUID purchaseId, Instant publishedAt) {
        return purchaseOutboxJpaRepository.markPublishedIfPending(
                purchaseId,
                OutboxStatus.PENDING.name(),
                OutboxStatus.PUBLISHED.name(),
                publishedAt) > 0;
    }

    @Override
    @Transactional
    public void markCompleted(UUID purchaseId, Instant completedAt) {
        purchaseOutboxJpaRepository.updateStatus(purchaseId, OutboxStatus.COMPLETED.name(), completedAt);
    }

    @Override
    @Transactional
    public void markFailed(UUID purchaseId, Instant completedAt) {
        purchaseOutboxJpaRepository.updateStatus(purchaseId, OutboxStatus.FAILED.name(), completedAt);
    }

    @Override
    @Transactional
    public boolean markFailedIfPublished(UUID purchaseId, Instant completedAt) {
        return purchaseOutboxJpaRepository.markFailedIfPublished(
                purchaseId,
                OutboxStatus.PUBLISHED.name(),
                OutboxStatus.FAILED.name(),
                completedAt) > 0;
    }

    @Override
    @Transactional
    public void revertToPending(UUID purchaseId) {
        purchaseOutboxJpaRepository.revertToPending(
                purchaseId,
                OutboxStatus.PUBLISHED.name(),
                OutboxStatus.PENDING.name());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderCreatedEvent> findEventByPurchaseId(UUID purchaseId) {
        return purchaseOutboxJpaRepository.findById(purchaseId)
                .map(row -> orderCreatedEventCodec.decode(row.getPayload()));
    }
}
