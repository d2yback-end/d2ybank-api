package com.d2y.bank.config.redis;

import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class RedisCacheConfig {

    /**
     * Per-cache TTL strategy:
     * - sys_params: 10 min (config rarely changes, but not too stale)
     * - news_content: 5 min (content updates more frequently)
     * - promo_content: 5 min
     * - account_balance: 30 sec (near-realtime for balance)
     * - user_profile: 15 min
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()))
                .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();
        cacheConfigs.put("sys_params", defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigs.put("news_content", defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigs.put("promo_content", defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigs.put("account_balance", defaultConfig.entryTtl(Duration.ofSeconds(30)));
        cacheConfigs.put("user_profile", defaultConfig.entryTtl(Duration.ofMinutes(15)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigs)
                .transactionAware()
                .build();
    }
}
