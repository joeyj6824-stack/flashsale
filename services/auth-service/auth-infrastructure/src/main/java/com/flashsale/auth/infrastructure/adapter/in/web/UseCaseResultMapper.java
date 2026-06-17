package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.common.Result;
import com.flashsale.auth.application.error.LoginError;
import com.flashsale.auth.application.error.LogoutError;
import com.flashsale.auth.application.error.RegisterUserError;
import com.flashsale.auth.application.error.UseCaseError;
import com.flashsale.auth.application.error.VerifyOtpError;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class UseCaseResultMapper {

    private static final Logger log = LoggerFactory.getLogger(UseCaseResultMapper.class);

    private final ErrorResponseFactory errorResponseFactory;

    public UseCaseResultMapper(ErrorResponseFactory errorResponseFactory) {
        this.errorResponseFactory = errorResponseFactory;
    }

    public <S> ResponseEntity<?> toResponse(Result<S, RegisterUserError> result, Supplier<Object> successBody) {
        return toResponse(result, successBody, this::httpStatusFor);
    }

    public ResponseEntity<?> toVerifyOtpResponse(Result<String, VerifyOtpError> result, Supplier<Object> successBody) {
        return toResponse(result, successBody, this::httpStatusFor);
    }

    public ResponseEntity<?> toLoginResponse(Result<String, LoginError> result, Supplier<Object> successBody) {
        return toResponse(result, successBody, this::httpStatusFor);
    }

    public ResponseEntity<?> toLogoutResponse(Result<Void, LogoutError> result, Supplier<Object> successBody) {
        return toResponse(result, successBody, this::httpStatusFor);
    }

    private <S, E extends UseCaseError> ResponseEntity<?> toResponse(
            Result<S, E> result,
            Supplier<Object> successBody,
            java.util.function.Function<E, HttpStatus> statusMapper) {
        if (result.isSuccess()) {
            return ResponseEntity.ok(successBody.get());
        }
        E error = result.error();
        HttpStatus status = statusMapper.apply(error);
        ErrorResponse body = errorResponseFactory.from(status, error);
        log.warn("error_id={} path={} status={}", error.errorId(), body.path(), status.value());
        return ResponseEntity.status(status).body(body);
    }

    private HttpStatus httpStatusFor(RegisterUserError error) {
        return switch (error) {
            case USER_ALREADY_EXISTS -> HttpStatus.CONFLICT;
            case INVALID_IDENTIFIER -> HttpStatus.BAD_REQUEST;
        };
    }

    private HttpStatus httpStatusFor(VerifyOtpError error) {
        return switch (error) {
            case USER_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_IDENTIFIER, INVALID_OTP, OTP_EXPIRED -> HttpStatus.BAD_REQUEST;
        };
    }

    private HttpStatus httpStatusFor(LoginError error) {
        return switch (error) {
            case USER_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case USER_NOT_VERIFIED -> HttpStatus.FORBIDDEN;
            case INVALID_CREDENTIALS -> HttpStatus.UNAUTHORIZED;
            case INVALID_IDENTIFIER -> HttpStatus.BAD_REQUEST;
        };
    }

    private HttpStatus httpStatusFor(LogoutError error) {
        return switch (error) {
            case MISSING_BEARER_TOKEN -> HttpStatus.UNAUTHORIZED;
        };
    }
}
