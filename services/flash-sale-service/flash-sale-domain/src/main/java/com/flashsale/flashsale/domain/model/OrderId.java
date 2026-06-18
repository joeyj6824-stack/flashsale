package com.flashsale.flashsale.domain.model;

import java.util.UUID;

public record OrderId(UUID value) {

    public static OrderId generate() {
        return new OrderId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
