package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.dto.LoginCommand;
import com.flashsale.auth.application.error.LoginError;
import com.flashsale.auth.application.dto.RefreshTokenCommand;
import com.flashsale.auth.application.dto.RegisterCommand;
import com.flashsale.auth.application.dto.VerifyOtpCommand;
import com.flashsale.auth.application.port.in.LoginUseCase;
import com.flashsale.auth.application.port.in.LogoutUseCase;
import com.flashsale.auth.application.port.in.RefreshTokenUseCase;
import com.flashsale.auth.application.port.in.RegisterUserUseCase;
import com.flashsale.auth.application.port.in.VerifyOtpUseCase;
import com.flashsale.auth.infrastructure.adapter.in.web.request.LoginRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.request.RefreshTokenRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.request.RegisterRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.request.VerifyOtpRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.auth.infrastructure.adapter.in.web.response.MessageResponse;
import com.flashsale.auth.infrastructure.adapter.in.web.response.TokenResponse;
import com.flashsale.auth.infrastructure.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController extends BaseController {

    private final RegisterUserUseCase registerUserUseCase;
    private final VerifyOtpUseCase verifyOtpUseCase;
    private final LoginUseCase loginUseCase;
    private final LogoutUseCase logoutUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;

    public AuthController(
            ApiResponseBuilder apiResponseBuilder,
            RegisterUserUseCase registerUserUseCase,
            VerifyOtpUseCase verifyOtpUseCase,
            LoginUseCase loginUseCase,
            LogoutUseCase logoutUseCase,
            RefreshTokenUseCase refreshTokenUseCase) {
        super(apiResponseBuilder);
        this.registerUserUseCase = registerUserUseCase;
        this.verifyOtpUseCase = verifyOtpUseCase;
        this.loginUseCase = loginUseCase;
        this.logoutUseCase = logoutUseCase;
        this.refreshTokenUseCase = refreshTokenUseCase;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse> register(@RequestBody RegisterRequest request) {
        var result = registerUserUseCase.register(
                new RegisterCommand(request.identifier(), request.password()));
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case INVALID_IDENTIFIER -> badRequest(result.error());
                case USER_ALREADY_EXISTS -> conflict(result.error());
            };
        }
        return ok(new MessageResponse("OTP sent"));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse> verifyOtp(@RequestBody VerifyOtpRequest request) {
        var result = verifyOtpUseCase.verify(
                new VerifyOtpCommand(request.identifier(), request.otp()));
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case INVALID_IDENTIFIER, INVALID_OTP, OTP_EXPIRED, OTP_ALREADY_USED -> badRequest(result.error());
                case USER_NOT_FOUND -> notFound(result.error());
                case USER_ALREADY_VERIFIED -> conflict(result.error());
            };
        }
        var tokens = result.value();
        return ok(new TokenResponse(tokens.accessToken(), tokens.refreshToken()));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(@RequestBody LoginRequest request) {
        var result = loginUseCase.login(new LoginCommand(request.identifier(), request.password()));
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case INVALID_IDENTIFIER -> badRequest(result.error());
                case USER_NOT_FOUND, INVALID_CREDENTIALS -> unauthorized(LoginError.INVALID_CREDENTIALS);
                case USER_NOT_VERIFIED -> forbidden(result.error());
            };
        }
        return ok(new TokenResponse(result.value().accessToken(), result.value().refreshToken()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse> refresh(@RequestBody RefreshTokenRequest request) {
        var result = refreshTokenUseCase.refresh(new RefreshTokenCommand(request.refreshToken()));
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case MISSING_REFRESH_TOKEN, INVALID_REFRESH_TOKEN -> badRequest(result.error());
                case USER_NOT_FOUND -> notFound(result.error());
            };
        }
        var tokens = result.value();
        return ok(new TokenResponse(tokens.accessToken(), tokens.refreshToken()));
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<ApiResponse> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        var result = logoutUseCase.logout(authorization);
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case MISSING_BEARER_TOKEN, INVALID_ACCESS_TOKEN -> unauthorized(result.error());
            };
        }
        return ok(new MessageResponse("Logged out"));
    }
}
