package com.flashsale.flashsale.infrastructure.adapter.out.cache;

import com.flashsale.flashsale.application.dto.FlashSaleProductView;
import com.flashsale.flashsale.application.dto.FlashSaleSlotView;
import com.flashsale.domain.model.MoneyMinorUnits;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.UserBalanceJpaEntity;
import com.flashsale.flashsale.infrastructure.adapter.out.persistence.UserBalanceJpaRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

@Component
public class RedisSlotWarmupAdapter {

    private final StringRedisTemplate redisTemplate;
    private final RedisKeyFactory redisKeyFactory;
    private final UserBalanceJpaRepository userBalanceJpaRepository;

    public RedisSlotWarmupAdapter(
            StringRedisTemplate redisTemplate,
            RedisKeyFactory redisKeyFactory,
            UserBalanceJpaRepository userBalanceJpaRepository) {
        this.redisTemplate = redisTemplate;
        this.redisKeyFactory = redisKeyFactory;
        this.userBalanceJpaRepository = userBalanceJpaRepository;
    }

    public boolean warmupIfNeeded(FlashSaleSlotView slot) {
        String warmedKey = redisKeyFactory.warmedKey(slot.slotId());
        String limitKey = redisKeyFactory.limitKey(slot.slotId());
        String soldKey = redisKeyFactory.soldKey(slot.slotId());

        if (isAlreadyWarmed(warmedKey, limitKey)) {
            return false;
        }
        clearStaleWarmupGuard(warmedKey, limitKey);

        Boolean won = redisTemplate.opsForValue().setIfAbsent(warmedKey, "1");
        if (!Boolean.TRUE.equals(won)) {
            return false;
        }

        redisTemplate.delete(limitKey);
        redisTemplate.delete(soldKey);

        for (FlashSaleProductView product : slot.products()) {
            redisTemplate.opsForHash().put(limitKey, product.productId().toString(), String.valueOf(product.originalQuantity()));
            redisTemplate.opsForHash().put(soldKey, product.productId().toString(), "0");
        }

        Map<String, String> balances = new HashMap<>();
        for (UserBalanceJpaEntity balance : userBalanceJpaRepository.findAll()) {
            balances.put(balance.getUserId().toString(), String.valueOf(MoneyMinorUnits.toMinorUnits(balance.getBalance())));
        }
        if (!balances.isEmpty()) {
            redisTemplate.opsForHash().putAll(redisKeyFactory.balanceKey(), balances);
        }

        Duration ttl = Duration.between(Instant.now(), slot.endTime()).plusHours(24);
        if (!ttl.isNegative() && !ttl.isZero()) {
            redisTemplate.expire(limitKey, ttl);
            redisTemplate.expire(soldKey, ttl);
            redisTemplate.expire(warmedKey, ttl);
        }
        redisTemplate.expire(redisKeyFactory.dailyKey(LocalDate.now(ZoneOffset.UTC)), Duration.ofHours(48));
        return true;
    }

    private boolean isAlreadyWarmed(String warmedKey, String limitKey) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(warmedKey))
                && Boolean.TRUE.equals(redisTemplate.hasKey(limitKey));
    }

    private void clearStaleWarmupGuard(String warmedKey, String limitKey) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(warmedKey))
                && !Boolean.TRUE.equals(redisTemplate.hasKey(limitKey))) {
            redisTemplate.delete(warmedKey);
        }
    }
}
