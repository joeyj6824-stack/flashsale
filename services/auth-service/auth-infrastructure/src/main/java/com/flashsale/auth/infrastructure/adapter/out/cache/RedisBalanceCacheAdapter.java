package com.flashsale.auth.infrastructure.adapter.out.cache;

import com.flashsale.auth.application.port.out.BalanceCachePort;
import com.flashsale.domain.model.UserId;
import com.flashsale.domain.redis.FlashSaleRedisKeys;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisBalanceCacheAdapter implements BalanceCachePort {

    private final StringRedisTemplate redisTemplate;

    public RedisBalanceCacheAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void increment(UserId userId, long minorUnits) {
        redisTemplate.opsForHash().increment(FlashSaleRedisKeys.USER_BALANCE, userId.toString(), minorUnits);
    }
}
