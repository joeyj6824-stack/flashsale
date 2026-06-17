package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.error.UseCaseError;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.auth.infrastructure.config.AuthApiProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class ApiResponseBuilder {

    private final AuthApiProperties authApiProperties;

    public ApiResponseBuilder(AuthApiProperties authApiProperties) {
        this.authApiProperties = authApiProperties;
    }

    public ApiResponse buildSuccess(int status, Object data, String message) {
        return new ApiResponse(
                status,
                timestamp(),
                currentPath(),
                message,
                null,
                null,
                null,
                data);
    }

    public ApiResponse buildError(int status, UseCaseError useCaseError) {
        return new ApiResponse(
                status,
                timestamp(),
                currentPath(),
                null,
                useCaseError.message(),
                useCaseError.errorId(),
                null,
                useCaseError.data());
    }

    public ApiResponse buildRateLimit(String path) {
        return new ApiResponse(
                429,
                timestamp(),
                path,
                null,
                "too many requests",
                "RateLimit001",
                null,
                null);
    }

    public ApiResponse buildSimpleError(int status, String path, String errorId, String error) {
        return new ApiResponse(
                status,
                timestamp(),
                path,
                null,
                error,
                errorId,
                null,
                null);
    }

    public ApiResponse buildInternal(int status, String stack) {
        String error = authApiProperties.isExposeErrorMessage() ? "internal server error" : null;
        String stackTrace = authApiProperties.isExposeErrorMessage() ? stack : null;
        return new ApiResponse(
                status,
                timestamp(),
                currentPath(),
                null,
                error,
                "Internal001",
                stackTrace,
                null);
    }

    private String timestamp() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private String currentPath() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest().getRequestURI();
        }
        return "";
    }
}
