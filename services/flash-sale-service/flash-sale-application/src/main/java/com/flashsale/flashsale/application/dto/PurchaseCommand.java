package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;

public record PurchaseCommand(UserId userId, ProductId productId) {
}
