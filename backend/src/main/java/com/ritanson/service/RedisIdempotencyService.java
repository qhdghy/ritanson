package com.ritanson.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class RedisIdempotencyService {

    private final StringRedisTemplate stringRedisTemplate;

    public RedisIdempotencyService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public boolean tryAcquire(String key, long ttlMillis) {
        Boolean ok = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", ttlMillis, TimeUnit.MILLISECONDS);
        return Boolean.TRUE.equals(ok);
    }
}


