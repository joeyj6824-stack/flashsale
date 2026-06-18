package com.flashsale.flashsale.infrastructure.adapter.in.web.response;

import com.flashsale.flashsale.domain.model.OrderStatus;

import java.util.UUID;

public record PurchaseResponse(UUID orderId, OrderStatus status) {
}
