package com.flashsale.auth.application.error;

import com.flashsale.application.error.UseCaseError;

public enum VerifyOtpError implements UseCaseError {

    INVALID_IDENTIFIER("VerifyOtp001", "identifier must be a valid email or phone number"),
    USER_NOT_FOUND("VerifyOtp002", "user not found"),
    INVALID_OTP("VerifyOtp003", "invalid otp"),
    OTP_EXPIRED("VerifyOtp004", "otp has expired"),
    USER_ALREADY_VERIFIED("VerifyOtp005", "user is already verified"),
    OTP_ALREADY_USED("VerifyOtp006", "otp is no longer valid");

    private final String errorId;
    private final String message;

    VerifyOtpError(String errorId, String message) {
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
