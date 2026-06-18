package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.ProductId;

import java.math.BigDecimal;

public record CurrentProductView(
        ProductId productId,
        String name,
        BigDecimal price,
        int quantityAvailable) {
}
