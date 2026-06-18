package com.flashsale.auth.application.error;

import com.flashsale.application.error.UseCaseError;

public enum IncrementBalanceError implements UseCaseError {

    INVALID_USER_ID("Balance001", "userId must be a valid UUID"),
    INVALID_AMOUNT("Balance001", "amount must be greater than zero"),
    USER_NOT_FOUND("Balance002", "user not found"),
    USER_NOT_VERIFIED("Balance003", "user is not verified");

    private final String errorId;
    private final String message;

    IncrementBalanceError(String errorId, String message) {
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
