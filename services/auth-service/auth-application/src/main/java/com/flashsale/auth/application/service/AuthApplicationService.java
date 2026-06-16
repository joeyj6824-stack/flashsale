package com.flashsale.auth.application.service;

import com.flashsale.auth.application.dto.LoginCommand;
import com.flashsale.auth.application.dto.RegisterCommand;
import com.flashsale.auth.application.dto.VerifyOtpCommand;
import com.flashsale.auth.application.port.in.LoginUseCase;
import com.flashsale.auth.application.port.in.LogoutUseCase;
import com.flashsale.auth.application.port.in.RegisterUserUseCase;
import com.flashsale.auth.application.port.in.VerifyOtpUseCase;
import com.flashsale.auth.application.port.out.IdentifierExistencePort;
import com.flashsale.auth.application.port.out.OtpSenderPort;
import com.flashsale.auth.application.port.out.PasswordEncoderPort;
import com.flashsale.auth.application.port.out.TokenBlacklistPort;
import com.flashsale.auth.application.port.out.TokenProviderPort;
import com.flashsale.auth.application.port.out.UserRepositoryPort;
import com.flashsale.auth.domain.exception.DuplicateUserException;
import com.flashsale.auth.domain.exception.UserNotFoundException;
import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.OtpChallenge;
import com.flashsale.auth.domain.model.User;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class AuthApplicationService implements
        RegisterUserUseCase,
        VerifyOtpUseCase,
        LoginUseCase,
        LogoutUseCase {

    private static final int OTP_LENGTH = 6;
    private static final long OTP_TTL_MINUTES = 5;

    private final UserRepositoryPort userRepository;
    private final IdentifierExistencePort identifierExistencePort;
    private final OtpSenderPort otpSender;
    private final PasswordEncoderPort passwordEncoder;
    private final TokenProviderPort tokenProvider;
    private final TokenBlacklistPort tokenBlacklist;
    private final SecureRandom secureRandom;

    public AuthApplicationService(
            UserRepositoryPort userRepository,
            IdentifierExistencePort identifierExistencePort,
            OtpSenderPort otpSender,
            PasswordEncoderPort passwordEncoder,
            TokenProviderPort tokenProvider,
            TokenBlacklistPort tokenBlacklist) {
        this.userRepository = userRepository;
        this.identifierExistencePort = identifierExistencePort;
        this.otpSender = otpSender;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.tokenBlacklist = tokenBlacklist;
        this.secureRandom = new SecureRandom();
    }

    @Override
    public void register(RegisterCommand command) {
        Identifier identifier = Identifier.of(command.identifier());
        if (identifierExistencePort.exists(identifier)) {
            throw new DuplicateUserException("user already exists");
        }

        String otpCode = generateOtpCode();
        OtpChallenge otpChallenge = OtpChallenge.create(
                otpCode,
                Instant.now().plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES));
        String passwordHash = passwordEncoder.encode(command.password());
        User user = User.register(identifier, passwordHash, otpChallenge);

        userRepository.save(user);
        identifierExistencePort.markRegistered(identifier);
        otpSender.sendOtp(identifier, otpCode);
    }

    @Override
    public String verify(VerifyOtpCommand command) {
        Identifier identifier = Identifier.of(command.identifier());
        User user = userRepository.findByIdentifier(identifier)
                .orElseThrow(() -> new UserNotFoundException("user not found"));

        User verifiedUser = user.verifyOtp(command.otp(), Instant.now());
        userRepository.save(verifiedUser);
        return tokenProvider.generateToken(verifiedUser.id());
    }

    @Override
    public String login(LoginCommand command) {
        Identifier identifier = Identifier.of(command.identifier());
        User user = userRepository.findByIdentifier(identifier)
                .orElseThrow(() -> new UserNotFoundException("user not found"));

        if (!user.verified()) {
            throw new IllegalStateException("user is not verified");
        }
        if (!user.matchesPassword(command.password(), passwordEncoder::matches)) {
            throw new IllegalArgumentException("invalid credentials");
        }

        return tokenProvider.generateToken(user.id());
    }

    @Override
    public void logout(String token) {
        tokenBlacklist.blacklist(token);
    }

    private String generateOtpCode() {
        int bound = (int) Math.pow(10, OTP_LENGTH);
        int code = secureRandom.nextInt(bound);
        return String.format("%0" + OTP_LENGTH + "d", code);
    }
}
