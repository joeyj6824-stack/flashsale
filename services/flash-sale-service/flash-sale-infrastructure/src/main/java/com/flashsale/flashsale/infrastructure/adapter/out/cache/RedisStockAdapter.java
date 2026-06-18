package com.flashsale.flashsale.infrastructure.adapter.out.cache;

import com.flashsale.flashsale.application.port.out.ReserveOutcome;
import com.flashsale.flashsale.application.port.out.StockQueryPort;
import com.flashsale.flashsale.application.port.out.StockReservePort;
import com.flashsale.flashsale.domain.model.FlashSaleId;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;
import com.flashsale.flashsale.infrastructure.config.FlashSaleQuotaProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Component
public class RedisStockAdapter implements StockReservePort, StockQueryPort {

    private final StringRedisTemplate redisTemplate;
    private final RedisKeyFactory redisKeyFactory;
    private final FlashSaleQuotaProperties flashSaleQuotaProperties;
    private final DefaultRedisScript<Long> reserveScript;
    private final DefaultRedisScript<Long> compensateScript;

    public RedisStockAdapter(
            StringRedisTemplate redisTemplate,
            RedisKeyFactory redisKeyFactory,
            FlashSaleQuotaProperties flashSaleQuotaProperties) {
        this.redisTemplate = redisTemplate;
        this.redisKeyFactory = redisKeyFactory;
        this.flashSaleQuotaProperties = flashSaleQuotaProperties;
        this.reserveScript = script("redis/purchase-reserve.lua");
        this.compensateScript = script("redis/purchase-compensate.lua");
    }

    @Override
    public ReserveOutcome reserve(
            FlashSaleId slotId,
            ProductId productId,
            UserId userId,
            long priceMinorUnits) {
        try {
            Long result = redisTemplate.execute(
                    reserveScript,
                    List.of(
                            redisKeyFactory.soldKey(slotId),
                            redisKeyFactory.limitKey(slotId),
                            redisKeyFactory.balanceKey(),
                            redisKeyFactory.userQuotaKey(userId)),
                    productId.toString(),
                    userId.toString(),
                    String.valueOf(priceMinorUnits),
                    String.valueOf(flashSaleQuotaProperties.getDailyLimit()),
                    String.valueOf(secondsUntilUtcMidnight()));
            return mapReserveResult(result);
        } catch (RedisConnectionFailureException exception) {
            return ReserveOutcome.UNAVAILABLE;
        }
    }

    @Override
    public void compensate(
            FlashSaleId slotId,
            ProductId productId,
            UserId userId,
            long priceMinorUnits) {
        redisTemplate.execute(
                compensateScript,
                List.of(
                        redisKeyFactory.soldKey(slotId),
                        redisKeyFactory.balanceKey(),
                        redisKeyFactory.userQuotaKey(userId)),
                productId.toString(),
                userId.toString(),
                String.valueOf(priceMinorUnits));
    }

    @Override
    public int getRemainingQuantity(FlashSaleId slotId, ProductId productId) {
        String sold = (String) redisTemplate.opsForHash().get(redisKeyFactory.soldKey(slotId), productId.toString());
        String limit = (String) redisTemplate.opsForHash().get(redisKeyFactory.limitKey(slotId), productId.toString());
        int soldCount = sold == null ? 0 : Integer.parseInt(sold);
        int limitCount = limit == null ? 0 : Integer.parseInt(limit);
        return Math.max(0, limitCount - soldCount);
    }

    private ReserveOutcome mapReserveResult(Long result) {
        if (result == null) {
            return ReserveOutcome.UNAVAILABLE;
        }
        return switch (result.intValue()) {
            case 1 -> ReserveOutcome.SUCCESS;
            case -1 -> ReserveOutcome.DAILY_QUOTA_EXCEEDED;
            case -2 -> ReserveOutcome.SOLD_OUT;
            case -3 -> ReserveOutcome.INSUFFICIENT_BALANCE;
            default -> ReserveOutcome.UNAVAILABLE;
        };
    }

    private static long secondsUntilUtcMidnight() {
        Instant now = Instant.now();
        Instant midnight = LocalDate.now(ZoneOffset.UTC).plusDays(1)
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);
        return Math.max(1, Duration.between(now, midnight).getSeconds());
    }

    private static DefaultRedisScript<Long> script(String path) {
        try {
            String source = new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setScriptText(source);
            script.setResultType(Long.class);
            return script;
        } catch (IOException exception) {
            throw new IllegalStateException("failed to load redis script: " + path, exception);
        }
    }
}
