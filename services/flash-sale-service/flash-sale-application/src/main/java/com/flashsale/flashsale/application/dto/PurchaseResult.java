package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.flashsale.domain.model.OrderStatus;

public record PurchaseResult(OrderId orderId, OrderStatus status) {
}
