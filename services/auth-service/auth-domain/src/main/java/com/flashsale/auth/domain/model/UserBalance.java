package com.flashsale.auth.domain.model;

import com.flashsale.domain.model.UserId;

import java.math.BigDecimal;
import java.util.Objects;

public final class UserBalance {

    private final UserId userId;
    private final BigDecimal amount;
    private final String currency;

    private UserBalance(UserId userId, BigDecimal amount, String currency) {
        this.userId = userId;
        this.amount = amount;
        this.currency = currency;
    }

    public static UserBalance zero(UserId userId, String currency) {
        return new UserBalance(userId, BigDecimal.ZERO, currency);
    }

    public static UserBalance of(UserId userId, BigDecimal amount, String currency) {
        if (amount == null || amount.signum() < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        return new UserBalance(userId, amount, currency);
    }

    public UserId userId() {
        return userId;
    }

    public BigDecimal amount() {
        return amount;
    }

    public String currency() {
        return currency;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserBalance that)) {
            return false;
        }
        return userId.equals(that.userId)
                && amount.compareTo(that.amount) == 0
                && currency.equals(that.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, amount, currency);
    }
}
