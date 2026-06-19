package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.application.error.UseCaseError;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class ApiResponseBuilder {

    private final Environment environment;

    public ApiResponseBuilder(Environment environment) {
        this.environment = environment;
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

    public ApiResponse buildInternal(int status, Throwable throwable) {
        String error = null;
        String stackTrace = null;
        if (shouldExposeInternalDetails()) {
            error = throwable.getMessage();
            if (error == null || error.isBlank()) {
                error = throwable.toString();
            }
            stackTrace = stackTraceToString(throwable);
        }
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

    private boolean shouldExposeInternalDetails() {
        for (String profile : environment.getActiveProfiles()) {
            if ("prod".equalsIgnoreCase(profile)) {
                return false;
            }
        }
        return true;
    }

    private String stackTraceToString(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return writer.toString();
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
