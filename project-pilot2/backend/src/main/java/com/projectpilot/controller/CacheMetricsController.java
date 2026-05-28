package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.service.cache.CacheMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 缓存监控指标控制器
 * 提供缓存性能监控和统计信息查询接口
 */
@RestController
@RequestMapping("/api/cache/metrics")
@RequiredArgsConstructor
public class CacheMetricsController {

    private final CacheMetricsService cacheMetricsService;

    /**
     * 获取全局缓存统计信息
     */
    @GetMapping("/global")
    public Result<CacheMetricsService.GlobalCacheMetrics> getGlobalMetrics() {
        return Result.success(cacheMetricsService.getGlobalMetrics());
    }

    /**
     * 获取指定缓存的统计信息
     */
    @GetMapping("/{cacheName}")
    public Result<CacheMetricsService.CacheMetrics> getCacheMetrics(@PathVariable String cacheName) {
        return Result.success(cacheMetricsService.getCacheMetrics(cacheName));
    }

    /**
     * 获取所有缓存的统计信息
     */
    @GetMapping("/all")
    public Result<Map<String, CacheMetricsService.CacheMetrics>> getAllCacheMetrics() {
        return Result.success(cacheMetricsService.getAllCacheMetrics());
    }

    /**
     * 获取指定缓存的命中率
     */
    @GetMapping("/{cacheName}/hit-rate")
    public Result<Double> getCacheHitRate(@PathVariable String cacheName) {
        return Result.success(cacheMetricsService.getHitRate(cacheName));
    }

    /**
     * 获取全局命中率
     */
    @GetMapping("/global/hit-rate")
    public Result<Double> getGlobalHitRate() {
        return Result.success(cacheMetricsService.getGlobalHitRate());
    }

    /**
     * 重置指定缓存的统计信息
     */
    @PostMapping("/{cacheName}/reset")
    public Result<Void> resetCacheStats(@PathVariable String cacheName) {
        cacheMetricsService.resetCacheStats(cacheName);
        return Result.success();
    }

    /**
     * 重置所有缓存的统计信息
     */
    @PostMapping("/reset-all")
    public Result<Void> resetAllStats() {
        cacheMetricsService.resetAllStats();
        return Result.success();
    }
}