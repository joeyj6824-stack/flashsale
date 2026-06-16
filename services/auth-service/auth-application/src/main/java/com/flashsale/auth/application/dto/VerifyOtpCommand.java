package com.flashsale.auth.application.dto;

public record VerifyOtpCommand(String identifier, String otp) {
}
