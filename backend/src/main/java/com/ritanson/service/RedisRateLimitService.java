package com.ritanson.service;

import com.ritanson.common.BusinessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.concurrent.TimeUnit;

@Service
public class RedisRateLimitService {

    private final StringRedisTemplate redis;

    public RedisRateLimitService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void checkBurst(Long userId, long intervalMillis) {
        String key = "rate:burst:" + userId;
        Boolean ok = redis.opsForValue().setIfAbsent(key, "1", intervalMillis, TimeUnit.MILLISECONDS);
        if (!Boolean.TRUE.equals(ok)) throw new BusinessException(2006, "抽奖频率过快");
    }

    public void checkDailyLimit(Long userId, int limit) {
        String day = LocalDate.now().toString();
        String key = "rate:daily:" + userId + ":" + day;
        Long cnt = redis.opsForValue().increment(key);
        // 设定 2 天过期，保证自然天内有效
        redis.expire(key, 2, TimeUnit.DAYS);
        if (cnt != null && cnt > limit) throw new BusinessException(2005, "已达到每日抽奖上限");
    }
}


