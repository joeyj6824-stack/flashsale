package com.flashsale.auth.application.port.out;

import com.flashsale.auth.domain.model.UserBalance;
import com.flashsale.domain.model.UserId;

import java.math.BigDecimal;

public interface UserBalanceRepositoryPort {

    UserBalance increment(UserId userId, BigDecimal amount, String currency);
}
