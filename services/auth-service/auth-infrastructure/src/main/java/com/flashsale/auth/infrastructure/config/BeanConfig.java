package com.flashsale.auth.infrastructure.config;

import com.flashsale.auth.application.port.in.LoginUseCase;
import com.flashsale.auth.application.port.in.LogoutUseCase;
import com.flashsale.auth.application.port.in.RefreshTokenUseCase;
import com.flashsale.auth.application.port.in.RegisterUserUseCase;
import com.flashsale.auth.application.port.in.VerifyOtpUseCase;
import com.flashsale.auth.application.port.out.BalanceCachePort;
import com.flashsale.auth.application.port.out.IdentifierExistencePort;
import com.flashsale.auth.application.port.out.OtpSenderPort;
import com.flashsale.auth.application.port.out.PasswordEncoderPort;
import com.flashsale.auth.application.port.out.TokenProviderPort;
import com.flashsale.auth.application.port.out.UserBalanceRepositoryPort;
import com.flashsale.auth.application.port.out.UserRepositoryPort;
import com.flashsale.auth.application.service.BalanceApplicationService;
import com.flashsale.auth.application.service.AuthApplicationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
@EnableConfigurationProperties({AuthApiProperties.class, InternalApiProperties.class})
public class BeanConfig {

    @Bean
    public BalanceApplicationService balanceApplicationService(
            UserRepositoryPort userRepositoryPort,
            UserBalanceRepositoryPort userBalanceRepositoryPort,
            BalanceCachePort balanceCachePort) {
        return new BalanceApplicationService(
                userRepositoryPort,
                userBalanceRepositoryPort,
                balanceCachePort);
    }

    @Bean
    public AuthApplicationService authApplicationService(
            UserRepositoryPort userRepositoryPort,
            IdentifierExistencePort identifierExistencePort,
            OtpSenderPort otpSenderPort,
            PasswordEncoderPort passwordEncoderPort,
            TokenProviderPort tokenProviderPort,
            BalanceApplicationService balanceApplicationService,
            @Value("${auth.register.initial-balance}") BigDecimal registerInitialBalance,
            @Value("${auth.register.initial-currency:VND}") String registerInitialCurrency) {
        return new AuthApplicationService(
                userRepositoryPort,
                identifierExistencePort,
                otpSenderPort,
                passwordEncoderPort,
                tokenProviderPort,
                balanceApplicationService,
                registerInitialBalance,
                registerInitialCurrency);
    }

    @Bean
    public RegisterUserUseCase registerUserUseCase(AuthApplicationService authApplicationService) {
        return authApplicationService;
    }

    @Bean
    public VerifyOtpUseCase verifyOtpUseCase(AuthApplicationService authApplicationService) {
        return authApplicationService;
    }

    @Bean
    public LoginUseCase loginUseCase(AuthApplicationService authApplicationService) {
        return authApplicationService;
    }

    @Bean
    public LogoutUseCase logoutUseCase(AuthApplicationService authApplicationService) {
        return authApplicationService;
    }

    @Bean
    public RefreshTokenUseCase refreshTokenUseCase(AuthApplicationService authApplicationService) {
        return authApplicationService;
    }
}
