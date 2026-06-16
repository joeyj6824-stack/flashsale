package com.flashsale.auth.infrastructure.adapter.out.cache;

import com.flashsale.auth.application.port.out.IdentifierExistencePort;
import com.flashsale.auth.domain.model.Identifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisIdentifierExistenceAdapter implements IdentifierExistencePort {

    private final StringRedisTemplate redisTemplate;
    private final Crc32BitOffsetCalculator offsetCalculator;
    private final String emailBitmapKey;
    private final String phoneBitmapKey;

    public RedisIdentifierExistenceAdapter(
            StringRedisTemplate redisTemplate,
            Crc32BitOffsetCalculator offsetCalculator,
            @Value("${auth.register.email-bitmap-key}") String emailBitmapKey,
            @Value("${auth.register.phone-bitmap-key}") String phoneBitmapKey) {
        this.redisTemplate = redisTemplate;
        this.offsetCalculator = offsetCalculator;
        this.emailBitmapKey = emailBitmapKey;
        this.phoneBitmapKey = phoneBitmapKey;
    }

    @Override
    public boolean exists(Identifier identifier) {
        String key = resolveKey(identifier);
        long offset = offsetCalculator.offset(identifier.value());
        Boolean bit = redisTemplate.opsForValue().getBit(key, offset);
        return Boolean.TRUE.equals(bit);
    }

    @Override
    public void markRegistered(Identifier identifier) {
        String key = resolveKey(identifier);
        long offset = offsetCalculator.offset(identifier.value());
        redisTemplate.opsForValue().setBit(key, offset, true);
    }

    private String resolveKey(Identifier identifier) {
        return identifier.isEmail() ? emailBitmapKey : phoneBitmapKey;
    }
}
