package com.flashsale.flashsale.application.port.out;

public enum ReserveOutcome {
    SUCCESS,
    DAILY_QUOTA_EXCEEDED,
    SOLD_OUT,
    INSUFFICIENT_BALANCE,
    UNAVAILABLE
}
