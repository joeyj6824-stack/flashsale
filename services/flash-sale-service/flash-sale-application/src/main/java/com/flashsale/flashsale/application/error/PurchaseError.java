package com.flashsale.flashsale.application.error;

import com.flashsale.application.error.UseCaseError;

public enum PurchaseError implements UseCaseError {
    NO_ACTIVE_SLOT("Purchase001", "no active flash sale slot"),
    PRODUCT_NOT_IN_SLOT("Purchase002", "product not in active flash sale"),
    DAILY_QUOTA_EXCEEDED("Purchase003", "daily purchase quota exceeded"),
    SOLD_OUT("Purchase004", "product sold out"),
    INSUFFICIENT_BALANCE("Purchase005", "insufficient balance"),
    RESERVE_UNAVAILABLE("Purchase006", "reservation service unavailable"),
    ORDER_PERSIST_FAILED("Purchase007", "failed to persist order"),
    ORDER_NOT_FOUND("Order001", "order not found");

    private final String errorId;
    private final String message;

    PurchaseError(String errorId, String message) {
        this.errorId = errorId;
        this.message = message;
    }

    @Override
    public String errorId() {
        return errorId;
    }

    @Override
    public String message() {
        return message;
    }
}
