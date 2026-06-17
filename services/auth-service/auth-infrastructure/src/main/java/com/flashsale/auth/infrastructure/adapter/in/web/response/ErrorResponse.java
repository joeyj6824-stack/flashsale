package com.flashsale.auth.infrastructure.adapter.in.web.response;

public record ErrorResponse(
        int code,
        String timestamp,
        String path,
        String error,
        String error_id,
        Object data) {
}
