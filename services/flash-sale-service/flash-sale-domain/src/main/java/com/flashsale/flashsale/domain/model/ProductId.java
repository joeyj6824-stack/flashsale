package com.flashsale.flashsale.domain.model;

import java.util.UUID;

public record ProductId(UUID value) {

    public static ProductId of(UUID value) {
        return new ProductId(value);
    }

    public static ProductId of(String raw) {
        return new ProductId(UUID.fromString(raw));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
