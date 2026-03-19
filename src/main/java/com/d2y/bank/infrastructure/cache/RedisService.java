package com.d2y.bank.infrastructure.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Centralized Redis abstraction.
 * All Redis interactions in D2YBank go through this service
 * to ensure consistent serialization, error handling, and TTL management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    // ── Basic Operations ───────────────────────────────────────

    public void set(String key, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            log.error("Redis SET failed for key [{}]: {}", key, e.getMessage());
        }
    }

    public void setString(String key, String value, Duration ttl) {
        try {
            stringRedisTemplate.opsForValue().set(key, value, ttl.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("Redis SET (string) failed for key [{}]: {}", key, e.getMessage());
        }
    }

    public Optional<Object> get(String key) {
        try {
            return Optional.ofNullable(redisTemplate.opsForValue().get(key));
        } catch (Exception e) {
            log.error("Redis GET failed for key [{}]: {}", key, e.getMessage());
            return Optional.empty();
        }
    }

    public Optional<String> getString(String key) {
        try {
            return Optional.ofNullable(stringRedisTemplate.opsForValue().get(key));
        } catch (Exception e) {
            log.error("Redis GET (string) failed for key [{}]: {}", key, e.getMessage());
            return Optional.empty();
        }
    }

    public <T> Optional<T> get(String key, Class<T> clazz) {
        try {
            Object raw = redisTemplate.opsForValue().get(key);
            if (raw == null) return Optional.empty();
            T value = objectMapper.convertValue(raw, clazz);
            return Optional.of(value);
        } catch (Exception e) {
            log.error("Redis GET (typed) failed for key [{}]: {}", key, e.getMessage());
            return Optional.empty();
        }
    }

    public <T> Optional<T> get(String key, TypeReference<T> typeRef) {
        try {
            Object raw = redisTemplate.opsForValue().get(key);
            if (raw == null) return Optional.empty();
            T value = objectMapper.convertValue(raw, typeRef);
            return Optional.of(value);
        } catch (Exception e) {
            log.error("Redis GET (typeRef) failed for key [{}]: {}", key, e.getMessage());
            return Optional.empty();
        }
    }

    public boolean delete(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.delete(key));
        } catch (Exception e) {
            log.error("Redis DELETE failed for key [{}]: {}", key, e.getMessage());
            return false;
        }
    }

    public boolean exists(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.error("Redis EXISTS failed for key [{}]: {}", key, e.getMessage());
            return false;
        }
    }

    // ── Token Blacklist ────────────────────────────────────────

    /**
     * Blacklists a JWT token ID (jti).
     * TTL should match the remaining token lifetime to avoid stale entries.
     */
    public void blacklistToken(String jti, Duration remainingTtl) {
        setString(jti, "blacklisted", remainingTtl);
    }

    public boolean isTokenBlacklisted(String key) {
        return exists(key);
    }

    // ── Rate Limiting (Sliding Window Counter) ─────────────────

    /**
     * Atomic rate limit check using Lua script.
     * Returns the current request count after increment.
     * If count exceeds maxRequests, the caller should reject.
     *
     * Uses a sliding window: key expires after windowSeconds.
     */
    public long incrementRateLimit(String key, int windowSeconds) {
        String luaScript = """
                local current = redis.call('INCR', KEYS[1])
                if current == 1 then
                    redis.call('EXPIRE', KEYS[1], ARGV[1])
                end
                return current
                """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>(luaScript, Long.class);
        try {
            Long count = stringRedisTemplate.execute(script,
                    Collections.singletonList(key),
                    String.valueOf(windowSeconds));
            return count != null ? count : 0;
        } catch (Exception e) {
            log.error("Redis rate limit increment failed for key [{}]: {}", key, e.getMessage());
            return 0; // Fail open — allow request if Redis is down
        }
    }

    // ── TTL Query ──────────────────────────────────────────────

    public long getTimeToLive(String key, TimeUnit unit) {
        try {
            Long ttl = redisTemplate.getExpire(key, unit);
            return ttl != null ? ttl : -2;
        } catch (Exception e) {
            log.error("Redis TTL query failed for key [{}]: {}", key, e.getMessage());
            return -2;
        }
    }
}
