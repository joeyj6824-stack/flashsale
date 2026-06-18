package com.flashsale.auth.application.error;

import com.flashsale.application.error.UseCaseError;

public enum LoginError implements UseCaseError {

    INVALID_IDENTIFIER("LogIn001", "identifier must be a valid email or phone number"),
    USER_NOT_FOUND("LogIn002", "user not found"),
    USER_NOT_VERIFIED("LogIn003", "user is not verified"),
    INVALID_CREDENTIALS("LogIn004", "invalid credentials");

    private final String errorId;
    private final String message;

    LoginError(String errorId, String message) {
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
