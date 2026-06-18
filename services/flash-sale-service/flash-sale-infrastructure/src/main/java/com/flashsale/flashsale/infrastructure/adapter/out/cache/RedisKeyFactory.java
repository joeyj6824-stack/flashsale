package com.flashsale.flashsale.infrastructure.adapter.out.cache;

import com.flashsale.domain.redis.FlashSaleRedisKeys;
import com.flashsale.flashsale.domain.model.FlashSaleId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
public class RedisKeyFactory {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public String soldKey(FlashSaleId slotId) {
        return FlashSaleRedisKeys.slotSold(slotId.value().toString());
    }

    public String limitKey(FlashSaleId slotId) {
        return FlashSaleRedisKeys.slotLimit(slotId.value().toString());
    }

    public String warmedKey(FlashSaleId slotId) {
        return FlashSaleRedisKeys.slotWarmed(slotId.value().toString());
    }

    public String dailyKey(LocalDate date) {
        return FlashSaleRedisKeys.userDaily(DAY_FORMAT.format(date));
    }

    public String balanceKey() {
        return FlashSaleRedisKeys.USER_BALANCE;
    }
}
