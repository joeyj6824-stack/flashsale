package com.flashsale.flashsale.application.port.out;

import com.flashsale.flashsale.application.dto.FlashSaleSlotView;

import java.util.Optional;

public interface FlashSaleConfigPort {

    Optional<FlashSaleSlotView> getActiveSlot();
}
