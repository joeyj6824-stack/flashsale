package com.flashsale.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyMinorUnits {

    private MoneyMinorUnits() {
    }

    public static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
