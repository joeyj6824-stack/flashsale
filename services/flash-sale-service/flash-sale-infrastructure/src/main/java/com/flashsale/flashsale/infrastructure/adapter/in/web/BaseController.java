package com.flashsale.flashsale.infrastructure.adapter.in.web;

import com.flashsale.application.error.UseCaseError;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;

public abstract class BaseController {

    private static final Logger log = LoggerFactory.getLogger(BaseController.class);

    private final ApiResponseBuilder apiResponseBuilder;

    protected BaseController(ApiResponseBuilder apiResponseBuilder) {
        this.apiResponseBuilder = apiResponseBuilder;
    }

    protected ResponseEntity<ApiResponse> ok(Object data) {
        return ResponseEntity.ok(apiResponseBuilder.buildSuccess(200, data, null));
    }

    protected ResponseEntity<ApiResponse> conflict(UseCaseError error) {
        return sendError(409, error);
    }

    protected ResponseEntity<ApiResponse> notFound(UseCaseError error) {
        return sendError(404, error);
    }

    protected ResponseEntity<ApiResponse> serviceUnavailable(UseCaseError error) {
        return sendError(503, error);
    }

    protected ResponseEntity<ApiResponse> sendError(int status, UseCaseError error) {
        ApiResponse body = apiResponseBuilder.buildError(status, error);
        log.warn("error_id={} path={} status={}", error.errorId(), body.path(), status);
        return ResponseEntity.status(status).body(body);
    }
}
