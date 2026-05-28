package com.projectpilot.config;

import lombok.extern.slf4j.Slf4j;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurerSupport;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.cache.annotation.EnableCaching;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Configuration
@EnableCaching
public class CacheConfig extends CachingConfigurerSupport {
    private final RedisConnectionFactory factory;

    // 缓存类型常量
    public static final String CACHE_USER_SESSION = "user:session";
    public static final String CACHE_PROJECT = "project";
    public static final String CACHE_STATIC_CONFIG = "static:config";
    public static final String CACHE_AI_CONVERSATION = "ai:conversation";
    public static final String CACHE_REPORT = "report";
    public static final String CACHE_TASK = "task";

    @Autowired
    public CacheConfig(RedisConnectionFactory factory) {
        this.factory = factory;
    }

    @Bean
    @Override
    public CacheManager cacheManager() {
        GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer()
                .configure(mapper -> {
                    mapper.registerModule(new JavaTimeModule());
                    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
                });

        // 默认配置
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(serializer))
                .computePrefixWith(cacheName -> "pp:cache:" + cacheName + ":");

        // 分层 TTL 配置
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();

        // 用户会话：30分钟
        cacheConfigurations.put(CACHE_USER_SESSION, defaultConfig.entryTtl(Duration.ofMinutes(30)));

        // 项目数据：1小时
        cacheConfigurations.put(CACHE_PROJECT, defaultConfig.entryTtl(Duration.ofHours(1)));

        // 静态配置：24小时
        cacheConfigurations.put(CACHE_STATIC_CONFIG, defaultConfig.entryTtl(Duration.ofHours(24)));

        // AI对话历史：7天
        cacheConfigurations.put(CACHE_AI_CONVERSATION, defaultConfig.entryTtl(Duration.ofDays(7)));

        // 报表缓存：5分钟（保持原有逻辑）
        cacheConfigurations.put(CACHE_REPORT, defaultConfig.entryTtl(Duration.ofMinutes(5)));

        // 任务缓存：30分钟
        cacheConfigurations.put(CACHE_TASK, defaultConfig.entryTtl(Duration.ofMinutes(30)));

        return RedisCacheManager.builder(this.factory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();
    }

    @Bean
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                log.warn("缓存读取失败，已降级: cache={}, key={}", cache != null ? cache.getName() : "null", key, exception);
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
                log.warn("缓存写入失败，已降级: cache={}, key={}", cache != null ? cache.getName() : "null", key, exception);
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
                log.warn("缓存驱逐失败，已降级: cache={}, key={}", cache != null ? cache.getName() : "null", key, exception);
            }

            @Override
            public void handleCacheClearError(RuntimeException exception, Cache cache) {
                log.warn("缓存清理失败，已降级: cache={}", cache != null ? cache.getName() : "null", exception);
            }
        };
    }
}
