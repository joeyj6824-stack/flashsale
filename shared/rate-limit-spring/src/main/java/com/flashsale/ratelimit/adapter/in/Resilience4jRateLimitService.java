package com.flashsale.ratelimit.adapter.in;

import com.flashsale.ratelimit.config.RateLimitProperties;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;

import java.time.Duration;
import java.util.Map;

public class Resilience4jRateLimitService {

    private final RateLimitProperties rateLimitProperties;
    private final RateLimiterRegistry registry;

    public Resilience4jRateLimitService(RateLimitProperties rateLimitProperties) {
        this.rateLimitProperties = rateLimitProperties;
        this.registry = RateLimiterRegistry.ofDefaults();
    }

    public boolean tryAcquire(String path, String clientIp) {
        RateLimitProperties.EndpointLimit limit = findLimitForPath(path);
        if (limit == null) {
            return true;
        }
        String key = limit.getPath() + ":" + clientIp;
        return registry.rateLimiter(key, toConfig(limit)).acquirePermission();
    }

    public int retryAfterSeconds(String path) {
        RateLimitProperties.EndpointLimit limit = findLimitForPath(path);
        return limit != null ? limit.getRefreshPeriodSeconds() : 60;
    }

    private RateLimiterConfig toConfig(RateLimitProperties.EndpointLimit limit) {
        return RateLimiterConfig.custom()
                .limitForPeriod(limit.getLimitForPeriod())
                .limitRefreshPeriod(Duration.ofSeconds(limit.getRefreshPeriodSeconds()))
                .timeoutDuration(Duration.ZERO)
                .build();
    }

    private RateLimitProperties.EndpointLimit findLimitForPath(String path) {
        for (Map.Entry<String, RateLimitProperties.EndpointLimit> entry
                : rateLimitProperties.getLimits().entrySet()) {
            RateLimitProperties.EndpointLimit limit = entry.getValue();
            if (limit.getPath() == null) {
                continue;
            }
            if (limit.getPath().endsWith("*")) {
                String prefix = limit.getPath().substring(0, limit.getPath().length() - 1);
                if (path.startsWith(prefix)) {
                    return limit;
                }
            } else if (limit.getPath().equals(path)) {
                return limit;
            }
        }
        return null;
    }
}
