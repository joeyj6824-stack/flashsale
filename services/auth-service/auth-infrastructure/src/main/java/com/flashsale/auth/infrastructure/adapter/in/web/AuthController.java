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
import org.springframework.http.ResponseEntity;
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
    private final UseCaseResultMapper resultMapper;

    public AuthController(
            RegisterUserUseCase registerUserUseCase,
            VerifyOtpUseCase verifyOtpUseCase,
            LoginUseCase loginUseCase,
            LogoutUseCase logoutUseCase,
            UseCaseResultMapper resultMapper) {
        this.registerUserUseCase = registerUserUseCase;
        this.verifyOtpUseCase = verifyOtpUseCase;
        this.loginUseCase = loginUseCase;
        this.logoutUseCase = logoutUseCase;
        this.resultMapper = resultMapper;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        return resultMapper.toResponse(
                registerUserUseCase.register(new RegisterCommand(request.identifier(), request.password())),
                () -> new MessageResponse("OTP sent"));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody VerifyOtpRequest request) {
        var result = verifyOtpUseCase.verify(new VerifyOtpCommand(request.identifier(), request.otp()));
        return resultMapper.toVerifyOtpResponse(result, () -> new TokenResponse(result.value()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        var result = loginUseCase.login(new LoginCommand(request.identifier(), request.password()));
        return resultMapper.toLoginResponse(result, () -> new TokenResponse(result.value()));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return resultMapper.toLogoutResponse(
                logoutUseCase.logout(authorization),
                () -> new MessageResponse("Logged out"));
    }
}
