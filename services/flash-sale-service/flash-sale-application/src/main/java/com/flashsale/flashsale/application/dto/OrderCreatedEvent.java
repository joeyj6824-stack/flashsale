package com.flashsale.flashsale.application.dto;

import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        UUID purchaseId,
        UUID itemId,
        UUID userId,
        UUID slotId,
        int quantity,
        long priceMinor,
        Instant occurredAt) {
}
