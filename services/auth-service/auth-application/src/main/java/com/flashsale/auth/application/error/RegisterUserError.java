package com.flashsale.auth.application.error;

import com.flashsale.application.error.UseCaseError;

public enum RegisterUserError implements UseCaseError {

    INVALID_IDENTIFIER("Register001", "identifier must be a valid email or phone number"),
    USER_ALREADY_EXISTS("Register002", "user already exists");

    private final String errorId;
    private final String message;

    RegisterUserError(String errorId, String message) {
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
