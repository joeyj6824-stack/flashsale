package com.flashsale.auth.infrastructure.adapter.in.web.response;

import java.math.BigDecimal;

public record BalanceResponse(String userId, BigDecimal balance, String currency) {
}
