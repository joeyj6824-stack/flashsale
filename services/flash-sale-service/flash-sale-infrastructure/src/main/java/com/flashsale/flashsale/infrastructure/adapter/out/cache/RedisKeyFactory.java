package com.flashsale.flashsale.infrastructure.adapter.out.cache;

import com.flashsale.domain.redis.FlashSaleRedisKeys;
import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.domain.model.UserId;
import org.springframework.stereotype.Component;

@Component
public class RedisKeyFactory {

    public String soldKey(FlashSaleId slotId) {
        return FlashSaleRedisKeys.slotSold(slotId.value().toString());
    }

    public String limitKey(FlashSaleId slotId) {
        return FlashSaleRedisKeys.slotLimit(slotId.value().toString());
    }

    public String warmedKey(FlashSaleId slotId) {
        return FlashSaleRedisKeys.slotWarmed(slotId.value().toString());
    }

    public String balanceKey() {
        return FlashSaleRedisKeys.USER_BALANCE;
    }

    public String userQuotaKey(UserId userId) {
        return FlashSaleRedisKeys.userQuota(userId.toString());
    }
}
