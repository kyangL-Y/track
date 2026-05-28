package com.projectpilot.service.cache;

import com.projectpilot.config.CacheConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.Collection;

/**
 * 统一缓存管理服务
 * 提供标准化的缓存操作和 key 命名规范
 * 仅依赖 Spring CacheManager，无需直接操作 RedisTemplate
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final CacheManager cacheManager;
    private final CacheMetricsService metricsService;

    // Key 命名规范：pp:cache:{type}:{business}:{id}
    private static final String KEY_SEPARATOR = ":";
    private static final String KEY_PREFIX = "pp:cache";

    /**
     * 构建标准化缓存 key
     */
    public String buildKey(String cacheType, String business, String id) {
        return String.join(KEY_SEPARATOR, KEY_PREFIX, cacheType, business, id);
    }

    /**
     * 构建标准化缓存 key（简化版）
     */
    public String buildKey(String cacheType, String id) {
        return String.join(KEY_SEPARATOR, KEY_PREFIX, cacheType, id);
    }

    /**
     * 获取缓存值
     */
    public <T> T get(String cacheName, String key, Class<T> type) {
        try {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                Cache.ValueWrapper wrapper = cache.get(key);
                if (wrapper != null) {
                    metricsService.recordHit(cacheName);
                    return type.cast(wrapper.get());
                }
            }
            metricsService.recordMiss(cacheName);
            return null;
        } catch (Exception e) {
            log.warn("缓存读取失败: cache={}, key={}", cacheName, key, e);
            metricsService.recordError(cacheName, "get");
            return null;
        }
    }

    /**
     * 设置缓存值
     */
    public void put(String cacheName, String key, Object value) {
        try {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.put(key, value);
                log.debug("缓存写入成功: cache={}, key={}", cacheName, key);
            }
        } catch (Exception e) {
            log.warn("缓存写入失败: cache={}, key={}", cacheName, key, e);
            metricsService.recordError(cacheName, "put");
        }
    }

    /**
     * 删除缓存
     */
    public void evict(String cacheName, String key) {
        try {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.evict(key);
                log.debug("缓存删除成功: cache={}, key={}", cacheName, key);
            }
        } catch (Exception e) {
            log.warn("缓存删除失败: cache={}, key={}", cacheName, key, e);
            metricsService.recordError(cacheName, "evict");
        }
    }

    /**
     * 清空指定缓存
     */
    public void clear(String cacheName) {
        try {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
                log.info("缓存清空成功: cache={}", cacheName);
            }
        } catch (Exception e) {
            log.warn("缓存清空失败: cache={}", cacheName, e);
            metricsService.recordError(cacheName, "clear");
        }
    }

    /**
     * 批量删除缓存（清空指定缓存名称下所有条目）
     */
    public void evictAll(String cacheName) {
        clear(cacheName);
    }

    /**
     * 检查缓存是否存在
     */
    public boolean exists(String cacheName, String key) {
        try {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                return cache.get(key) != null;
            }
            return false;
        } catch (Exception e) {
            log.warn("检查缓存存在性失败: cache={}, key={}", cacheName, key, e);
            return false;
        }
    }

    // 业务专用方法

    /**
     * 用户会话缓存
     */
    public void putUserSession(String userId, Object session) {
        put(CacheConfig.CACHE_USER_SESSION, buildKey("user", userId), session);
    }

    public <T> T getUserSession(String userId, Class<T> type) {
        return get(CacheConfig.CACHE_USER_SESSION, buildKey("user", userId), type);
    }

    public void evictUserSession(String userId) {
        evict(CacheConfig.CACHE_USER_SESSION, buildKey("user", userId));
    }

    /**
     * 项目数据缓存
     */
    public void putProject(String projectId, Object project) {
        put(CacheConfig.CACHE_PROJECT, projectId, project);
    }

    public <T> T getProject(String projectId, Class<T> type) {
        return get(CacheConfig.CACHE_PROJECT, projectId, type);
    }

    public void evictProject(String projectId) {
        evict(CacheConfig.CACHE_PROJECT, projectId);
    }

    /**
     * AI 对话历史缓存
     */
    public void putAiConversation(String conversationId, Object conversation) {
        put(CacheConfig.CACHE_AI_CONVERSATION, buildKey("conv", conversationId), conversation);
    }

    public <T> T getAiConversation(String conversationId, Class<T> type) {
        return get(CacheConfig.CACHE_AI_CONVERSATION, buildKey("conv", conversationId), type);
    }

    /**
     * 静态配置缓存
     */
    public void putStaticConfig(String configKey, Object config) {
        put(CacheConfig.CACHE_STATIC_CONFIG, buildKey("config", configKey), config);
    }

    public <T> T getStaticConfig(String configKey, Class<T> type) {
        return get(CacheConfig.CACHE_STATIC_CONFIG, buildKey("config", configKey), type);
    }
}