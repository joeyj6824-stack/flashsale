package com.flashsale.auth.application.error;

public interface UseCaseError {

    String errorId();

    String message();

    default Object data() {
        return null;
    }
}
