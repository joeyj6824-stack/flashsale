package com.flashsale.auth.infrastructure.adapter.in.web.request;

public record VerifyOtpRequest(String identifier, String otp) {
}
