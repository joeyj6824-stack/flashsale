package com.flashsale.auth.application.dto;

import java.math.BigDecimal;

public record BalanceView(String userId, BigDecimal balance, String currency) {
}
