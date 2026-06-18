package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.ProductId;

import java.math.BigDecimal;
import java.util.UUID;

public record FlashSaleProductView(
        UUID flashSaleProductId,
        ProductId productId,
        String productName,
        BigDecimal salePrice,
        int originalQuantity,
        long priceMinorUnits) {
}
