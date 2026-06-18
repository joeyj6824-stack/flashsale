package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processed_events")
public class ProcessedEventJpaEntity {

    @Id
    @Column(name = "purchase_id")
    private UUID purchaseId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "price_minor", nullable = false)
    private long priceMinor;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedEventJpaEntity() {
    }

    public ProcessedEventJpaEntity(
            UUID purchaseId,
            UUID itemId,
            UUID userId,
            int quantity,
            long priceMinor,
            Instant processedAt) {
        this.purchaseId = purchaseId;
        this.itemId = itemId;
        this.userId = userId;
        this.quantity = quantity;
        this.priceMinor = priceMinor;
        this.processedAt = processedAt;
    }
}
