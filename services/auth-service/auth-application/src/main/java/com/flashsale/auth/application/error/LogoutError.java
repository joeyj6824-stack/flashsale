package com.flashsale.auth.application.error;

import com.flashsale.application.error.UseCaseError;

public enum LogoutError implements UseCaseError {

    MISSING_BEARER_TOKEN("Logout001", "missing bearer token"),
    INVALID_ACCESS_TOKEN("Logout002", "invalid access token");

    private final String errorId;
    private final String message;

    LogoutError(String errorId, String message) {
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
