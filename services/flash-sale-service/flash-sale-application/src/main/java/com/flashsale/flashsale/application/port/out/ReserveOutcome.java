package com.flashsale.flashsale.application.port.out;

public enum ReserveOutcome {
    SUCCESS,
    DAILY_LIMIT_REACHED,
    SOLD_OUT,
    INSUFFICIENT_BALANCE,
    UNAVAILABLE
}
