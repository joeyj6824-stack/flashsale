package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.error.UseCaseError;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ErrorResponse;
import com.flashsale.auth.infrastructure.config.AuthApiProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class ErrorResponseFactory {

    private final AuthApiProperties authApiProperties;

    public ErrorResponseFactory(AuthApiProperties authApiProperties) {
        this.authApiProperties = authApiProperties;
    }

    public ErrorResponse from(HttpStatus status, UseCaseError useCaseError) {
        return build(status, useCaseError.errorId(), useCaseError.message());
    }

    public ErrorResponse internal(HttpStatus status) {
        String error = authApiProperties.isExposeErrorMessage() ? "internal server error" : null;
        return build(status, "Internal001", error);
    }

    private ErrorResponse build(HttpStatus status, String errorId, String error) {
        return new ErrorResponse(
                status.value(),
                Instant.now().truncatedTo(ChronoUnit.SECONDS).toString(),
                currentPath(),
                error,
                errorId,
                null);
    }

    private String currentPath() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest().getRequestURI();
        }
        return "";
    }
}
