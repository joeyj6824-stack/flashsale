package com.flashsale.flashsale.infrastructure.adapter.in.web.response;

import java.math.BigDecimal;
import java.util.UUID;

public record CurrentProductResponse(UUID productId, String name, BigDecimal price, int quantityAvailable) {
}
