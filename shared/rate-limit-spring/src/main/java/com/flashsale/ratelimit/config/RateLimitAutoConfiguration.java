package com.flashsale.ratelimit.config;

import com.flashsale.ratelimit.adapter.in.RateLimitFilter;
import com.flashsale.ratelimit.adapter.in.Resilience4jRateLimitService;
import com.flashsale.ratelimit.port.RateLimitDeniedHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(RateLimitProperties.class)
@ConditionalOnProperty(prefix = "rate-limit", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RateLimitAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Resilience4jRateLimitService resilience4jRateLimitService(RateLimitProperties rateLimitProperties) {
        return new Resilience4jRateLimitService(rateLimitProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public RateLimitFilter rateLimitFilter(
            RateLimitProperties rateLimitProperties,
            Resilience4jRateLimitService rateLimitService,
            RateLimitDeniedHandler deniedHandler) {
        return new RateLimitFilter(rateLimitProperties, rateLimitService, deniedHandler);
    }
}
