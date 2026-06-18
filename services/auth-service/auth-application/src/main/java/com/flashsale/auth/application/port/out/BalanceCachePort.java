package com.flashsale.auth.application.port.out;

import com.flashsale.domain.model.MoneyMinorUnits;
import com.flashsale.domain.model.UserId;

import java.math.BigDecimal;

public interface BalanceCachePort {

    void increment(UserId userId, long minorUnits);

    default void increment(UserId userId, BigDecimal amount) {
        increment(userId, MoneyMinorUnits.toMinorUnits(amount));
    }
}
