package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.dto.LoginCommand;
import com.flashsale.auth.application.dto.RegisterCommand;
import com.flashsale.auth.application.dto.VerifyOtpCommand;
import com.flashsale.auth.application.port.in.LoginUseCase;
import com.flashsale.auth.application.port.in.LogoutUseCase;
import com.flashsale.auth.application.port.in.RegisterUserUseCase;
import com.flashsale.auth.application.port.in.VerifyOtpUseCase;
import com.flashsale.auth.infrastructure.adapter.in.web.request.LoginRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.request.RegisterRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.request.VerifyOtpRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.response.MessageResponse;
import com.flashsale.auth.infrastructure.adapter.in.web.response.TokenResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final RegisterUserUseCase registerUserUseCase;
    private final VerifyOtpUseCase verifyOtpUseCase;
    private final LoginUseCase loginUseCase;
    private final LogoutUseCase logoutUseCase;

    public AuthController(
            RegisterUserUseCase registerUserUseCase,
            VerifyOtpUseCase verifyOtpUseCase,
            LoginUseCase loginUseCase,
            LogoutUseCase logoutUseCase) {
        this.registerUserUseCase = registerUserUseCase;
        this.verifyOtpUseCase = verifyOtpUseCase;
        this.loginUseCase = loginUseCase;
        this.logoutUseCase = logoutUseCase;
    }

    @PostMapping("/register")
    public MessageResponse register(@RequestBody RegisterRequest request) {
        registerUserUseCase.register(new RegisterCommand(request.identifier(), request.password()));
        return new MessageResponse("OTP sent");
    }

    @PostMapping("/verify-otp")
    public TokenResponse verifyOtp(@RequestBody VerifyOtpRequest request) {
        String token = verifyOtpUseCase.verify(new VerifyOtpCommand(request.identifier(), request.otp()));
        return new TokenResponse(token);
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody LoginRequest request) {
        String token = loginUseCase.login(new LoginCommand(request.identifier(), request.password()));
        return new TokenResponse(token);
    }

    @PostMapping("/logout")
    public MessageResponse logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        String token = extractBearerToken(authorization);
        logoutUseCase.logout(token);
        return new MessageResponse("Logged out");
    }

    private String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new IllegalArgumentException("missing bearer token");
        }
        return authorization.substring("Bearer ".length()).trim();
    }
}
