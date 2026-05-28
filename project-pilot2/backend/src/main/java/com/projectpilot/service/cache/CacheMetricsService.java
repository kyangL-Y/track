package com.projectpilot.service.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * 缓存监控指标服务
 * 提供缓存命中率、操作计数、性能监控等功能
 */
@Slf4j
@Service
public class CacheMetricsService {

    // 缓存统计数据
    private final ConcurrentHashMap<String, CacheStats> cacheStatsMap = new ConcurrentHashMap<>();

    // 全局统计
    private final LongAdder totalHits = new LongAdder();
    private final LongAdder totalMisses = new LongAdder();
    private final LongAdder totalErrors = new LongAdder();

    /**
     * 缓存统计数据结构
     */
    private static class CacheStats {
        private final LongAdder hits = new LongAdder();
        private final LongAdder misses = new LongAdder();
        private final LongAdder errors = new LongAdder();
        private final AtomicLong lastAccessTime = new AtomicLong(System.currentTimeMillis());
        private final ConcurrentHashMap<String, LongAdder> operationCounts = new ConcurrentHashMap<>();

        public void recordHit() {
            hits.increment();
            lastAccessTime.set(System.currentTimeMillis());
        }

        public void recordMiss() {
            misses.increment();
            lastAccessTime.set(System.currentTimeMillis());
        }

        public void recordError(String operation) {
            errors.increment();
            operationCounts.computeIfAbsent(operation + "_error", k -> new LongAdder()).increment();
            lastAccessTime.set(System.currentTimeMillis());
        }

        public void recordOperation(String operation) {
            operationCounts.computeIfAbsent(operation, k -> new LongAdder()).increment();
        }

        public double getHitRate() {
            long totalRequests = hits.sum() + misses.sum();
            return totalRequests == 0 ? 0.0 : (double) hits.sum() / totalRequests;
        }

        public long getHits() { return hits.sum(); }
        public long getMisses() { return misses.sum(); }
        public long getErrors() { return errors.sum(); }
        public long getLastAccessTime() { return lastAccessTime.get(); }
        public long getOperationCount(String operation) {
            return operationCounts.getOrDefault(operation, new LongAdder()).sum();
        }
    }

    /**
     * 记录缓存命中
     */
    public void recordHit(String cacheName) {
        CacheStats stats = getOrCreateStats(cacheName);
        stats.recordHit();
        totalHits.increment();

        log.debug("缓存命中: cache={}, 当前命中率={:.2f}%",
                cacheName, stats.getHitRate() * 100);
    }

    /**
     * 记录缓存未命中
     */
    public void recordMiss(String cacheName) {
        CacheStats stats = getOrCreateStats(cacheName);
        stats.recordMiss();
        totalMisses.increment();

        log.debug("缓存未命中: cache={}, 当前命中率={:.2f}%",
                cacheName, stats.getHitRate() * 100);
    }

    /**
     * 记录缓存错误
     */
    public void recordError(String cacheName, String operation) {
        CacheStats stats = getOrCreateStats(cacheName);
        stats.recordError(operation);
        totalErrors.increment();

        log.warn("缓存操作错误: cache={}, operation={}, 总错误数={}",
                cacheName, operation, stats.getErrors());
    }

    /**
     * 记录缓存操作
     */
    public void recordOperation(String cacheName, String operation, Duration duration) {
        CacheStats stats = getOrCreateStats(cacheName);
        stats.recordOperation(operation);

        log.debug("缓存操作完成: cache={}, operation={}, duration={}ms",
                cacheName, operation, duration.toMillis());
    }

    /**
     * 获取缓存命中率
     */
    public double getHitRate(String cacheName) {
        CacheStats stats = cacheStatsMap.get(cacheName);
        return stats != null ? stats.getHitRate() : 0.0;
    }

    /**
     * 获取全局命中率
     */
    public double getGlobalHitRate() {
        long totalRequests = totalHits.sum() + totalMisses.sum();
        return totalRequests == 0 ? 0.0 : (double) totalHits.sum() / totalRequests;
    }

    /**
     * 获取缓存统计信息
     */
    public CacheMetrics getCacheMetrics(String cacheName) {
        CacheStats stats = cacheStatsMap.get(cacheName);
        if (stats == null) {
            return new CacheMetrics(cacheName, 0, 0, 0, 0.0, 0);
        }

        return new CacheMetrics(
                cacheName,
                stats.getHits(),
                stats.getMisses(),
                stats.getErrors(),
                stats.getHitRate(),
                stats.getLastAccessTime()
        );
    }

    /**
     * 获取所有缓存的统计信息
     */
    public java.util.Map<String, CacheMetrics> getAllCacheMetrics() {
        java.util.Map<String, CacheMetrics> result = new java.util.HashMap<>();
        cacheStatsMap.forEach((cacheName, stats) -> {
            result.put(cacheName, new CacheMetrics(
                    cacheName,
                    stats.getHits(),
                    stats.getMisses(),
                    stats.getErrors(),
                    stats.getHitRate(),
                    stats.getLastAccessTime()
            ));
        });
        return result;
    }

    /**
     * 获取全局统计信息
     */
    public GlobalCacheMetrics getGlobalMetrics() {
        return new GlobalCacheMetrics(
                totalHits.sum(),
                totalMisses.sum(),
                totalErrors.sum(),
                getGlobalHitRate(),
                cacheStatsMap.size()
        );
    }

    /**
     * 重置指定缓存的统计信息
     */
    public void resetCacheStats(String cacheName) {
        cacheStatsMap.remove(cacheName);
        log.info("缓存统计信息已重置: cache={}", cacheName);
    }

    /**
     * 重置所有统计信息
     */
    public void resetAllStats() {
        cacheStatsMap.clear();
        totalHits.reset();
        totalMisses.reset();
        totalErrors.reset();
        log.info("所有缓存统计信息已重置");
    }

    /**
     * 获取或创建缓存统计对象
     */
    private CacheStats getOrCreateStats(String cacheName) {
        return cacheStatsMap.computeIfAbsent(cacheName, k -> {
            CacheStats stats = new CacheStats();
            log.debug("创建缓存统计对象: cache={}", cacheName);
            return stats;
        });
    }

    /**
     * 缓存指标数据传输对象
     */
    public static class CacheMetrics {
        private final String cacheName;
        private final long hits;
        private final long misses;
        private final long errors;
        private final double hitRate;
        private final long lastAccessTime;

        public CacheMetrics(String cacheName, long hits, long misses, long errors,
                           double hitRate, long lastAccessTime) {
            this.cacheName = cacheName;
            this.hits = hits;
            this.misses = misses;
            this.errors = errors;
            this.hitRate = hitRate;
            this.lastAccessTime = lastAccessTime;
        }

        // Getters
        public String getCacheName() { return cacheName; }
        public long getHits() { return hits; }
        public long getMisses() { return misses; }
        public long getErrors() { return errors; }
        public double getHitRate() { return hitRate; }
        public long getLastAccessTime() { return lastAccessTime; }
        public long getTotalRequests() { return hits + misses; }

        @Override
        public String toString() {
            return String.format("CacheMetrics{cache='%s', hits=%d, misses=%d, errors=%d, hitRate=%.2f%%, lastAccess=%s}",
                    cacheName, hits, misses, errors, hitRate * 100,
                    Instant.ofEpochMilli(lastAccessTime));
        }
    }

    /**
     * 全局缓存指标数据传输对象
     */
    public static class GlobalCacheMetrics {
        private final long totalHits;
        private final long totalMisses;
        private final long totalErrors;
        private final double globalHitRate;
        private final int cacheCount;

        public GlobalCacheMetrics(long totalHits, long totalMisses, long totalErrors,
                                 double globalHitRate, int cacheCount) {
            this.totalHits = totalHits;
            this.totalMisses = totalMisses;
            this.totalErrors = totalErrors;
            this.globalHitRate = globalHitRate;
            this.cacheCount = cacheCount;
        }

        // Getters
        public long getTotalHits() { return totalHits; }
        public long getTotalMisses() { return totalMisses; }
        public long getTotalErrors() { return totalErrors; }
        public double getGlobalHitRate() { return globalHitRate; }
        public int getCacheCount() { return cacheCount; }
        public long getTotalRequests() { return totalHits + totalMisses; }

        @Override
        public String toString() {
            return String.format("GlobalCacheMetrics{hits=%d, misses=%d, errors=%d, hitRate=%.2f%%, caches=%d}",
                    totalHits, totalMisses, totalErrors, globalHitRate * 100, cacheCount);
        }
    }
}