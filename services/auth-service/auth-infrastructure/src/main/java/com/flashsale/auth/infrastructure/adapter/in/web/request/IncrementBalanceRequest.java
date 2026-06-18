package com.flashsale.auth.infrastructure.adapter.in.web.request;

import java.math.BigDecimal;

public record IncrementBalanceRequest(String userId, BigDecimal amount, String currency) {
}
