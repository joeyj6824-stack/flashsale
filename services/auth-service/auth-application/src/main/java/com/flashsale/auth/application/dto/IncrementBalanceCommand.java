package com.flashsale.auth.application.dto;

import java.math.BigDecimal;

public record IncrementBalanceCommand(String userId, BigDecimal amount, String currency) {
}
