package com.flashsale.auth.application.service;

import com.flashsale.application.common.Result;
import com.flashsale.auth.application.dto.LoginCommand;
import com.flashsale.auth.application.dto.RefreshTokenCommand;
import com.flashsale.auth.application.dto.RegisterCommand;
import com.flashsale.auth.application.dto.TokenPair;
import com.flashsale.auth.application.dto.VerifyOtpCommand;
import com.flashsale.auth.application.error.LoginError;
import com.flashsale.auth.application.error.LogoutError;
import com.flashsale.auth.application.error.RefreshTokenError;
import com.flashsale.auth.application.error.RegisterUserError;
import com.flashsale.application.error.UseCaseError;
import com.flashsale.auth.application.error.VerifyOtpError;
import com.flashsale.auth.application.port.in.LoginUseCase;
import com.flashsale.auth.application.port.in.LogoutUseCase;
import com.flashsale.auth.application.port.in.RefreshTokenUseCase;
import com.flashsale.auth.application.port.in.RegisterUserUseCase;
import com.flashsale.auth.application.port.in.VerifyOtpUseCase;
import com.flashsale.auth.application.port.out.IdentifierExistencePort;
import com.flashsale.auth.application.port.out.OtpSenderPort;
import com.flashsale.auth.application.port.out.PasswordEncoderPort;
import com.flashsale.auth.application.port.out.TokenProviderPort;
import com.flashsale.auth.application.port.out.UserRepositoryPort;
import com.flashsale.auth.application.service.BalanceApplicationService;
import com.flashsale.auth.domain.exception.InvalidOtpException;
import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.OtpChallenge;
import com.flashsale.auth.domain.model.User;
import com.flashsale.domain.model.UserId;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class AuthApplicationService implements
        RegisterUserUseCase,
        VerifyOtpUseCase,
        LoginUseCase,
        LogoutUseCase,
        RefreshTokenUseCase {

    private static final int OTP_LENGTH = 6;
    private static final long OTP_TTL_MINUTES = 5;

    private final UserRepositoryPort userRepository;
    private final IdentifierExistencePort identifierExistencePort;
    private final OtpSenderPort otpSender;
    private final PasswordEncoderPort passwordEncoder;
    private final TokenProviderPort tokenProvider;
    private final BalanceApplicationService balanceApplicationService;
    private final BigDecimal registerInitialBalance;
    private final String registerInitialCurrency;
    private final SecureRandom secureRandom;

    public AuthApplicationService(
            UserRepositoryPort userRepository,
            IdentifierExistencePort identifierExistencePort,
            OtpSenderPort otpSender,
            PasswordEncoderPort passwordEncoder,
            TokenProviderPort tokenProvider,
            BalanceApplicationService balanceApplicationService,
            BigDecimal registerInitialBalance,
            String registerInitialCurrency) {
        this.userRepository = userRepository;
        this.identifierExistencePort = identifierExistencePort;
        this.otpSender = otpSender;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.balanceApplicationService = balanceApplicationService;
        this.registerInitialBalance = registerInitialBalance;
        this.registerInitialCurrency = registerInitialCurrency;
        this.secureRandom = new SecureRandom();
    }

    @Override
    public Result<Void, RegisterUserError> register(RegisterCommand command) {
        Result<Identifier, RegisterUserError> identifierResult = parseIdentifier(
                command.identifier(),
                RegisterUserError.INVALID_IDENTIFIER);
        if (!identifierResult.isSuccess()) {
            return Result.fail(identifierResult.error());
        }

        Identifier identifier = identifierResult.value();
        if (identifierExistencePort.exists(identifier)) {
            return Result.fail(RegisterUserError.USER_ALREADY_EXISTS);
        }

        String otpCode = generateOtpCode();
        OtpChallenge otpChallenge = OtpChallenge.create(
                passwordEncoder.encode(otpCode),
                Instant.now().plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES));
        String passwordHash = passwordEncoder.encode(command.password());
        User user = User.register(identifier, passwordHash, otpChallenge);

        userRepository.save(user);
        balanceApplicationService.creditInitialBalance(
                user.id(),
                registerInitialBalance,
                registerInitialCurrency);
        identifierExistencePort.markRegistered(identifier);
        otpSender.sendOtp(identifier, otpCode);
        return Result.ok(null);
    }

    @Override
    public Result<TokenPair, VerifyOtpError> verify(VerifyOtpCommand command) {
        Result<Identifier, VerifyOtpError> identifierResult = parseIdentifier(
                command.identifier(),
                VerifyOtpError.INVALID_IDENTIFIER);
        if (!identifierResult.isSuccess()) {
            return Result.fail(identifierResult.error());
        }

        if (command.otp() == null || !command.otp().matches("\\d{6}")) {
            return Result.fail(VerifyOtpError.INVALID_OTP);
        }

        Identifier identifier = identifierResult.value();
        User user = userRepository.findByIdentifier(identifier).orElse(null);
        if (user == null) {
            return Result.fail(VerifyOtpError.USER_NOT_FOUND);
        }
        if (user.verified()) {
            return Result.fail(VerifyOtpError.USER_ALREADY_VERIFIED);
        }
        if (user.otpChallenge() == null) {
            return Result.fail(VerifyOtpError.OTP_ALREADY_USED);
        }

        try {
            User verifiedUser = user.verifyOtp(command.otp(), Instant.now(), passwordEncoder::matches);
            userRepository.save(verifiedUser);
            return Result.ok(tokenProvider.generateTokenPair(verifiedUser.id()));
        } catch (InvalidOtpException exception) {
            return Result.fail(mapOtpFailure(exception));
        }
    }

    @Override
    public Result<TokenPair, LoginError> login(LoginCommand command) {
        Result<Identifier, LoginError> identifierResult = parseIdentifier(
                command.identifier(),
                LoginError.INVALID_IDENTIFIER);
        if (!identifierResult.isSuccess()) {
            return Result.fail(identifierResult.error());
        }

        Identifier identifier = identifierResult.value();
        User user = userRepository.findByIdentifier(identifier).orElse(null);
        if (user == null) {
            return Result.fail(LoginError.INVALID_CREDENTIALS);
        }
        if (!user.verified()) {
            return Result.fail(LoginError.USER_NOT_VERIFIED);
        }
        if (!user.matchesPassword(command.password(), passwordEncoder::matches)) {
            return Result.fail(LoginError.INVALID_CREDENTIALS);
        }

        return Result.ok(tokenProvider.generateTokenPair(user.id()));
    }

    @Override
    public Result<TokenPair, RefreshTokenError> refresh(RefreshTokenCommand command) {
        if (command.refreshToken() == null || command.refreshToken().isBlank()) {
            return Result.fail(RefreshTokenError.MISSING_REFRESH_TOKEN);
        }

        String refreshToken = command.refreshToken().trim();

        UserId userId;
        try {
            userId = tokenProvider.parseRefreshToken(refreshToken);
        } catch (IllegalArgumentException exception) {
            return Result.fail(RefreshTokenError.INVALID_REFRESH_TOKEN);
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return Result.fail(RefreshTokenError.USER_NOT_FOUND);
        }

        return Result.ok(tokenProvider.generateTokenPair(user.id()));
    }

    @Override
    public Result<Void, LogoutError> logout(String authorizationHeader) {
        Result<String, LogoutError> tokenResult = extractBearerToken(authorizationHeader);
        if (!tokenResult.isSuccess()) {
            return Result.fail(tokenResult.error());
        }

        String token = tokenResult.value();

        try {
            tokenProvider.parseAccessToken(token);
        } catch (IllegalArgumentException exception) {
            return Result.fail(LogoutError.INVALID_ACCESS_TOKEN);
        }

        return Result.ok(null);
    }

    private <E extends UseCaseError> Result<Identifier, E> parseIdentifier(
            String raw,
            E invalidError) {
        try {
            return Result.ok(Identifier.of(raw));
        } catch (IllegalArgumentException exception) {
            return Result.fail(invalidError);
        }
    }

    private VerifyOtpError mapOtpFailure(InvalidOtpException exception) {
        if ("otp has expired".equals(exception.getMessage())) {
            return VerifyOtpError.OTP_EXPIRED;
        }
        return VerifyOtpError.INVALID_OTP;
    }

    private Result<String, LogoutError> extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Result.fail(LogoutError.MISSING_BEARER_TOKEN);
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        if (token.isEmpty()) {
            return Result.fail(LogoutError.MISSING_BEARER_TOKEN);
        }
        return Result.ok(token);
    }

    private String generateOtpCode() {
        int bound = (int) Math.pow(10, OTP_LENGTH);
        int code = secureRandom.nextInt(bound);
        return String.format("%0" + OTP_LENGTH + "d", code);
    }
}
