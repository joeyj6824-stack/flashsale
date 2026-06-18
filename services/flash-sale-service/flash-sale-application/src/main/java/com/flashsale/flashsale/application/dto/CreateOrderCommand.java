package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateOrderCommand(
        OrderId orderId,
        UserId userId,
        UUID flashSaleProductId,
        FlashSaleId slotId,
        ProductId productId,
        BigDecimal totalAmount,
        LocalDate orderDate) {
}
