package com.flashsale.auth.application.service;

import com.flashsale.application.common.Result;
import com.flashsale.auth.application.dto.BalanceView;
import com.flashsale.auth.application.dto.IncrementBalanceCommand;
import com.flashsale.auth.application.error.IncrementBalanceError;
import com.flashsale.auth.application.port.out.BalanceCachePort;
import com.flashsale.auth.application.port.out.UserBalanceRepositoryPort;
import com.flashsale.auth.application.port.out.UserRepositoryPort;
import com.flashsale.auth.domain.model.User;
import com.flashsale.auth.domain.model.UserBalance;
import com.flashsale.domain.model.MoneyMinorUnits;
import com.flashsale.domain.model.UserId;

import java.math.BigDecimal;

public class BalanceApplicationService {

    private static final String DEFAULT_CURRENCY = "VND";

    private final UserRepositoryPort userRepository;
    private final UserBalanceRepositoryPort userBalanceRepository;
    private final BalanceCachePort balanceCachePort;

    public BalanceApplicationService(
            UserRepositoryPort userRepository,
            UserBalanceRepositoryPort userBalanceRepository,
            BalanceCachePort balanceCachePort) {
        this.userRepository = userRepository;
        this.userBalanceRepository = userBalanceRepository;
        this.balanceCachePort = balanceCachePort;
    }

    public Result<BalanceView, IncrementBalanceError> increment(IncrementBalanceCommand command) {
        UserId userId;
        try {
            userId = UserId.of(command.userId());
        } catch (IllegalArgumentException exception) {
            return Result.fail(IncrementBalanceError.INVALID_USER_ID);
        }

        BigDecimal amount = command.amount();
        if (amount == null || amount.signum() <= 0) {
            return Result.fail(IncrementBalanceError.INVALID_AMOUNT);
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return Result.fail(IncrementBalanceError.USER_NOT_FOUND);
        }
        if (!user.verified()) {
            return Result.fail(IncrementBalanceError.USER_NOT_VERIFIED);
        }

        String currency = resolveCurrency(command.currency());
        UserBalance updated = userBalanceRepository.increment(userId, amount, currency);
        balanceCachePort.increment(userId, amount);
        return Result.ok(toView(updated));
    }

    public void creditInitialBalance(UserId userId, BigDecimal amount, String currency) {
        if (amount == null || amount.signum() <= 0) {
            return;
        }
        String resolvedCurrency = resolveCurrency(currency);
        userBalanceRepository.increment(userId, amount, resolvedCurrency);
        balanceCachePort.increment(userId, MoneyMinorUnits.toMinorUnits(amount));
    }

    private String resolveCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return DEFAULT_CURRENCY;
        }
        return currency.trim().toUpperCase();
    }

    private BalanceView toView(UserBalance balance) {
        return new BalanceView(
                balance.userId().toString(),
                balance.amount(),
                balance.currency());
    }
}
