package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;

public interface StockReservePort {

    ReserveOutcome reserve(
            FlashSaleId slotId,
            ProductId productId,
            UserId userId,
            long priceMinorUnits);

    void compensate(
            FlashSaleId slotId,
            ProductId productId,
            UserId userId,
            long priceMinorUnits);
}
