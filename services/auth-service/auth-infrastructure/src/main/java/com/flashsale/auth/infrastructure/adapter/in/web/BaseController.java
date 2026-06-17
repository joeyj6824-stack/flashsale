package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.error.UseCaseError;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public abstract class BaseController {

    private static final Logger log = LoggerFactory.getLogger(BaseController.class);

    private final ApiResponseBuilder apiResponseBuilder;

    protected BaseController(ApiResponseBuilder apiResponseBuilder) {
        this.apiResponseBuilder = apiResponseBuilder;
    }

    protected ResponseEntity<ApiResponse> ok(Object data) {
        return ResponseEntity.ok(apiResponseBuilder.buildSuccess(HttpStatus.OK.value(), data, "OK"));
    }

    protected ResponseEntity<ApiResponse> created(Object data) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apiResponseBuilder.buildSuccess(HttpStatus.CREATED.value(), data, "Created"));
    }

    protected ResponseEntity<ApiResponse> badRequest(UseCaseError error) {
        return sendError(HttpStatus.BAD_REQUEST.value(), error);
    }

    protected ResponseEntity<ApiResponse> unauthorized(UseCaseError error) {
        return sendError(HttpStatus.UNAUTHORIZED.value(), error);
    }

    protected ResponseEntity<ApiResponse> forbidden(UseCaseError error) {
        return sendError(HttpStatus.FORBIDDEN.value(), error);
    }

    protected ResponseEntity<ApiResponse> notFound(UseCaseError error) {
        return sendError(HttpStatus.NOT_FOUND.value(), error);
    }

    protected ResponseEntity<ApiResponse> conflict(UseCaseError error) {
        return sendError(HttpStatus.CONFLICT.value(), error);
    }

    protected ResponseEntity<ApiResponse> internalServerError(UseCaseError error) {
        return sendError(HttpStatus.INTERNAL_SERVER_ERROR.value(), error);
    }

    protected ResponseEntity<ApiResponse> serviceUnavailable(UseCaseError error) {
        return sendError(HttpStatus.SERVICE_UNAVAILABLE.value(), error);
    }

    protected ResponseEntity<ApiResponse> sendError(int status, UseCaseError error) {
        ApiResponse body = apiResponseBuilder.buildError(status, error);
        log.warn("error_id={} path={} status={}", error.errorId(), body.path(), status);
        return ResponseEntity.status(status).body(body);
    }
}
