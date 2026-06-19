package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.flashsale.domain.model.OrderStatus;
import com.flashsale.flashsale.domain.model.ProductId;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderStatusView(
        OrderId orderId,
        ProductId productId,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt) {
}
