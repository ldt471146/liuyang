package com.traffic.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final StringRedisTemplate stringRedisTemplate;

    public boolean isBlacklisted(String tokenId) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(buildKey(tokenId)));
    }

    public void blacklist(String tokenId, long ttlMillis) {
        if (ttlMillis <= 0) {
            return;
        }
        stringRedisTemplate.opsForValue().set(buildKey(tokenId), "1", Duration.ofMillis(ttlMillis));
    }

    private String buildKey(String tokenId) {
        return "auth:token:blacklist:" + tokenId;
    }
}
