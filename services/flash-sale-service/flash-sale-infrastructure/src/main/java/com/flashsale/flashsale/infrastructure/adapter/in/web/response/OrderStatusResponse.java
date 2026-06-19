package com.flashsale.flashsale.infrastructure.adapter.in.web.response;

import com.flashsale.flashsale.domain.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderStatusResponse(
        UUID orderId,
        UUID productId,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt) {
}
