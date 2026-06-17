package com.flashsale.auth.infrastructure.adapter.in.web.response;

public record ApiResponse(
        int code,
        String timestamp,
        String path,
        String message,
        String error,
        String error_id,
        String stack,
        Object data) {
}
