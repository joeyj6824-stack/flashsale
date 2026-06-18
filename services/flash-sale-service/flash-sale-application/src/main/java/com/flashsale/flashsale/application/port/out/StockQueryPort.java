package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;

public interface StockQueryPort {

    int getRemainingQuantity(FlashSaleId slotId, ProductId productId);
}
