package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;

import java.time.LocalDate;

public record PurchaseEvent(
        FlashSaleId slotId,
        ProductId productId,
        UserId userId,
        LocalDate orderDate) {
}
