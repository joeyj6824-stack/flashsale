package com.flashsale.auth.infrastructure.config;

import com.flashsale.auth.infrastructure.adapter.out.cache.Crc32BitOffsetCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedisConfig {

    @Bean
    public Crc32BitOffsetCalculator crc32BitOffsetCalculator(
            @Value("${auth.register.bitmap-size}") long bitmapSize) {
        return new Crc32BitOffsetCalculator(bitmapSize);
    }
}
