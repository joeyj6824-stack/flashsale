package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ApiResponseBuilder apiResponseBuilder;

    public GlobalExceptionHandler(ApiResponseBuilder apiResponseBuilder) {
        this.apiResponseBuilder = apiResponseBuilder;
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse> handleNotFound(NoResourceFoundException exception) {
        ApiResponse body = apiResponseBuilder.buildSimpleError(
                HttpStatus.NOT_FOUND.value(),
                exception.getResourcePath(),
                "NotFound001",
                "endpoint not found");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleUnexpectedException(Exception exception) {
        log.error("error_id=Internal001", exception);
        ApiResponse body = apiResponseBuilder.buildInternal(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                stackTraceToString(exception));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private String stackTraceToString(Exception exception) {
        java.io.StringWriter writer = new java.io.StringWriter();
        exception.printStackTrace(new java.io.PrintWriter(writer));
        return writer.toString();
    }
}
