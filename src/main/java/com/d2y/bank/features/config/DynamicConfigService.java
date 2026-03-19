package com.d2y.bank.features.config;

import com.d2y.bank.common.constants.RedisKeys;
import com.d2y.bank.common.exceptions.ResourceNotFoundException;
import com.d2y.bank.infrastructure.cache.RedisService;
import com.d2y.bank.monitoring.audit.AuditAction;
import com.d2y.bank.monitoring.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * DynamicConfigService — The Parameterization Engine of D2YBank.
 *
 * This is the SINGLE SOURCE OF TRUTH for all configurable parameters.
 * No business logic should ever hardcode limits, fees, or feature flags.
 *
 * Read path (hot):
 *   1. Check Redis cache first (TTL: 10 min)
 *   2. Fallback to database
 *   3. Cache the result in Redis
 *
 * Write path (cold, CMS only):
 *   1. Update database
 *   2. Invalidate Redis cache
 *   3. Write audit log
 *
 * Usage examples:
 *   configService.getString("app.support.phone")             → "021-1234567"
 *   configService.getDecimal("transfer.limit.daily.gold")    → 500000000.00
 *   configService.getBoolean("feature.toggle.qris")          → true
 *   configService.getInteger("otp.expiry.seconds")           → 300
 *   configService.getByGroup("transfer.limit")               → Map of all transfer limits
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicConfigService {

    private final SystemParameterRepository parameterRepository;
    private final RedisService redisService;
    private final AuditService auditService;

    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    // ═══════════════════════════════════════════════════════════
    // TYPE-SAFE GETTERS (Read Path)
    // ═══════════════════════════════════════════════════════════

    /**
     * Retrieves a parameter value as String.
     * Throws ResourceNotFoundException if the key does not exist.
     */
    public String getString(String key) {
        return getRawValue(key);
    }

    /**
     * Retrieves with a fallback default (never throws).
     */
    public String getString(String key, String defaultValue) {
        try {
            return getRawValue(key);
        } catch (ResourceNotFoundException e) {
            log.debug("Config key [{}] not found, using default: {}", key, defaultValue);
            return defaultValue;
        }
    }

    public int getInteger(String key) {
        String value = getRawValue(key);
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    String.format("Config key [%s] value [%s] is not a valid integer", key, value));
        }
    }

    public int getInteger(String key, int defaultValue) {
        try {
            return getInteger(key);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public long getLong(String key) {
        String value = getRawValue(key);
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    String.format("Config key [%s] value [%s] is not a valid long", key, value));
        }
    }

    public BigDecimal getDecimal(String key) {
        String value = getRawValue(key);
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    String.format("Config key [%s] value [%s] is not a valid decimal", key, value));
        }
    }

    public BigDecimal getDecimal(String key, BigDecimal defaultValue) {
        try {
            return getDecimal(key);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String key) {
        String value = getRawValue(key);
        return "true".equalsIgnoreCase(value.trim()) || "1".equals(value.trim());
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        try {
            return getBoolean(key);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * Checks if a feature toggle is enabled.
     * Convention: feature toggle keys start with "feature.toggle."
     */
    public boolean isFeatureEnabled(String featureName) {
        return getBoolean("feature.toggle." + featureName, false);
    }

    // ═══════════════════════════════════════════════════════════
    // GROUP RETRIEVAL
    // ═══════════════════════════════════════════════════════════

    /**
     * Returns all parameters in a group as a key→value map.
     * Useful for loading all transfer limits at once, all fee configs, etc.
     */
    public Map<String, String> getByGroup(String group) {
        // Try Redis cache first
        String cacheKey = RedisKeys.SYS_PARAM_GROUP + group;
        Optional<Object> cached = redisService.get(cacheKey);
        if (cached.isPresent() && cached.get() instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, String> cachedMap = (Map<String, String>) cached.get();
            return cachedMap;
        }

        // Fallback to DB
        List<SystemParameter> params = parameterRepository.findByParamGroupAndActiveTrue(group);
        Map<String, String> result = params.stream()
                .collect(Collectors.toMap(SystemParameter::getParamKey, SystemParameter::getParamValue));

        // Cache the group
        if (!result.isEmpty()) {
            redisService.set(cacheKey, result, CACHE_TTL);
        }

        return result;
    }

    // ═══════════════════════════════════════════════════════════
    // WRITE PATH (CMS Operations)
    // ═══════════════════════════════════════════════════════════

    /**
     * Creates or updates a system parameter.
     * Invalidates all related caches and writes an audit trail.
     */
    @Transactional
    public SystemParameter upsert(String key, String value, String group,
                                  String dataType, String description, boolean sensitive) {
        Optional<SystemParameter> existing = parameterRepository.findByParamKeyAndActiveTrue(key);

        SystemParameter param;
        String oldValue = null;

        if (existing.isPresent()) {
            param = existing.get();
            oldValue = param.getParamValue();
            param.setParamValue(value);
            param.setParamGroup(group);
            param.setDataType(dataType);
            param.setDescription(description);
            param.setSensitive(sensitive);
        } else {
            param = SystemParameter.builder()
                    .paramKey(key)
                    .paramValue(value)
                    .paramGroup(group)
                    .dataType(dataType)
                    .description(description)
                    .active(true)
                    .sensitive(sensitive)
                    .build();
        }

        SystemParameter saved = parameterRepository.save(param);

        // Invalidate caches
        invalidateCache(key, group);

        // Audit trail
        auditService.log(AuditAction.CONFIG_UPDATE, "SystemParameter", key,
                String.format("Parameter [%s] updated: %s → %s",
                        key,
                        sensitive ? "***" : oldValue,
                        sensitive ? "***" : value),
                oldValue, value);

        log.info("System parameter [{}] updated by CMS", key);
        return saved;
    }

    /**
     * Deactivates a parameter (soft delete — never physically remove config).
     */
    @Transactional
    public void deactivate(String key) {
        SystemParameter param = parameterRepository.findByParamKeyAndActiveTrue(key)
                .orElseThrow(() -> new ResourceNotFoundException("SystemParameter", "key", key));

        param.setActive(false);
        parameterRepository.save(param);

        invalidateCache(key, param.getParamGroup());

        auditService.log(AuditAction.CONFIG_UPDATE, "SystemParameter", key,
                "Parameter deactivated: " + key);
    }

    // ═══════════════════════════════════════════════════════════
    // INTERNAL
    // ═══════════════════════════════════════════════════════════

    /**
     * Core read method with Redis-first caching.
     */
    private String getRawValue(String key) {
        // 1. Redis cache
        String cacheKey = RedisKeys.sysParam(key);
        Optional<String> cached = redisService.getString(cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        // 2. Database
        SystemParameter param = parameterRepository.findByParamKeyAndActiveTrue(key)
                .orElseThrow(() -> new ResourceNotFoundException("SystemParameter", "key", key));

        // 3. Cache in Redis
        redisService.setString(cacheKey, param.getParamValue(), CACHE_TTL);

        return param.getParamValue();
    }

    /**
     * Invalidates both individual key cache and group cache.
     */
    private void invalidateCache(String key, String group) {
        redisService.delete(RedisKeys.sysParam(key));
        if (group != null) {
            redisService.delete(RedisKeys.SYS_PARAM_GROUP + group);
        }
        log.debug("Cache invalidated for param [{}] group [{}]", key, group);
    }
}
