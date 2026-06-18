package com.flashsale.flashsale.domain.model;

import java.util.UUID;

public record FlashSaleId(UUID value) {

    public static FlashSaleId of(UUID value) {
        return new FlashSaleId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
