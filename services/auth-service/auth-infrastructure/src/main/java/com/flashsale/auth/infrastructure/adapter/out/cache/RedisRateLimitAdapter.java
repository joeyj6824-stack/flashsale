package com.flashsale.auth.infrastructure.adapter.out.cache;

import com.flashsale.auth.infrastructure.config.RateLimitProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class RedisRateLimitAdapter {

    private final StringRedisTemplate redisTemplate;
    private final RateLimitProperties rateLimitProperties;
    private final String keyPrefix;

    public RedisRateLimitAdapter(
            StringRedisTemplate redisTemplate,
            RateLimitProperties rateLimitProperties,
            @Value("${auth.rate-limit.redis-key-prefix:auth:ratelimit:}") String keyPrefix) {
        this.redisTemplate = redisTemplate;
        this.rateLimitProperties = rateLimitProperties;
        this.keyPrefix = keyPrefix;
    }

    public boolean tryAcquire(String path, String clientIp) {
        RateLimitProperties.EndpointLimit limit = findLimitForPath(path);
        if (limit == null) {
            return true;
        }

        String key = keyPrefix + path + ":" + clientIp;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofSeconds(limit.getRefreshPeriodSeconds()));
        }
        return count != null && count <= limit.getLimitForPeriod();
    }

    public int retryAfterSeconds(String path) {
        RateLimitProperties.EndpointLimit limit = findLimitForPath(path);
        return limit != null ? limit.getRefreshPeriodSeconds() : 60;
    }

    private RateLimitProperties.EndpointLimit findLimitForPath(String path) {
        for (Map.Entry<String, RateLimitProperties.EndpointLimit> entry : rateLimitProperties.getLimits().entrySet()) {
            RateLimitProperties.EndpointLimit limit = entry.getValue();
            if (limit.getPath() != null && limit.getPath().equals(path)) {
                return limit;
            }
        }
        return null;
    }
}
