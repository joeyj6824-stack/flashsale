package com.flashsale.flashsale.infrastructure.adapter.out.cache;

import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
public class RedisKeyFactory {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public String soldKey(FlashSaleId slotId) {
        return "fs:slot:" + slotId.value() + ":sold";
    }

    public String limitKey(FlashSaleId slotId) {
        return "fs:slot:" + slotId.value() + ":limit";
    }

    public String warmedKey(FlashSaleId slotId) {
        return "fs:slot:" + slotId.value() + ":warmed";
    }

    public String dailyKey(LocalDate date) {
        return "fs:user:" + DAY_FORMAT.format(date);
    }

    public String balanceKey() {
        return "fs:user:balance";
    }
}
