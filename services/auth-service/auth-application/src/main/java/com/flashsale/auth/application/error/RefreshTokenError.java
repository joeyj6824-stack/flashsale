package com.flashsale.auth.application.error;

import com.flashsale.application.error.UseCaseError;

public enum RefreshTokenError implements UseCaseError {

    MISSING_REFRESH_TOKEN("Refresh001", "missing refresh token"),
    INVALID_REFRESH_TOKEN("Refresh002", "invalid refresh token"),
    USER_NOT_FOUND("Refresh004", "user not found");

    private final String errorId;
    private final String message;

    RefreshTokenError(String errorId, String message) {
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
