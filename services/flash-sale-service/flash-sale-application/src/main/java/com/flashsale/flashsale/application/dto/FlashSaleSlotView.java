package com.flashsale.flashsale.application.dto;

import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record FlashSaleSlotView(
        FlashSaleId slotId,
        String name,
        Instant startTime,
        Instant endTime,
        List<FlashSaleProductView> products) {
}
