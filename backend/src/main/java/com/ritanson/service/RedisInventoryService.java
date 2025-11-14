package com.ritanson.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class RedisInventoryService {
    private final StringRedisTemplate redis;

    private static final String LUA_DECR_IF_POSITIVE =
            "local v = redis.call('GET', KEYS[1]);" +
            "if not v then return -1 end;" +
            "local n = tonumber(v);" +
            "if n and n > 0 then return redis.call('DECR', KEYS[1]) else return 0 end;";

    public RedisInventoryService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private String keyFixed(Long fixedId) { return "stock:fixed:" + fixedId; }

    public int getOrInitStock(Long fixedId, int dbStockLeft) {
        String key = keyFixed(fixedId);
        String val = redis.opsForValue().get(key);
        if (val == null) {
            redis.opsForValue().set(key, String.valueOf(Math.max(0, dbStockLeft)));
            return Math.max(0, dbStockLeft);
        }
        try { return Integer.parseInt(val); } catch (NumberFormatException e) { return 0; }
    }

    public int getStock(Long fixedId) {
        String val = redis.opsForValue().get(keyFixed(fixedId));
        if (val == null) return -1;
        try { return Integer.parseInt(val); } catch (NumberFormatException e) { return 0; }
    }

    public long tryDecrement(Long fixedId) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(LUA_DECR_IF_POSITIVE, Long.class);
        Long res = redis.execute(script, Collections.singletonList(keyFixed(fixedId)));
        return res == null ? 0L : res;
    }

    public void increment(Long fixedId) {
        redis.opsForValue().increment(keyFixed(fixedId));
    }
}


