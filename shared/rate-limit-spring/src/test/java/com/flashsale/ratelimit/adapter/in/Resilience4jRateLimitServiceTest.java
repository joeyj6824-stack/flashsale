package com.flashsale.ratelimit.adapter.in;

import com.flashsale.ratelimit.config.RateLimitProperties;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Resilience4jRateLimitServiceTest {

    @Test
    void blocksAfterLimitForPeriod() {
        RateLimitProperties properties = new RateLimitProperties();
        RateLimitProperties.EndpointLimit login = new RateLimitProperties.EndpointLimit();
        login.setPath("/auth/login");
        login.setLimitForPeriod(3);
        login.setRefreshPeriodSeconds(60);
        Map<String, RateLimitProperties.EndpointLimit> limits = new LinkedHashMap<>();
        limits.put("login", login);
        properties.setLimits(limits);

        Resilience4jRateLimitService service = new Resilience4jRateLimitService(properties);
        String path = "/auth/login";
        String ip = "127.0.0.1";

        assertTrue(service.tryAcquire(path, ip));
        assertTrue(service.tryAcquire(path, ip));
        assertTrue(service.tryAcquire(path, ip));
        assertFalse(service.tryAcquire(path, ip));
    }

    @Test
    void allowsUnconfiguredPaths() {
        RateLimitProperties properties = new RateLimitProperties();
        Resilience4jRateLimitService service = new Resilience4jRateLimitService(properties);

        for (int i = 0; i < 20; i++) {
            assertTrue(service.tryAcquire("/auth/health", "127.0.0.1"));
        }
    }
}
