package com.projectpilot.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(0)
public class RateLimitFilter implements Filter {

    @Value("${security.rate-limit.auth.enabled:true}")
    private boolean enabled;

    @Value("${security.rate-limit.auth.max-attempts:10}")
    private int maxAttempts;

    @Value("${security.rate-limit.auth.window-ms:60000}")
    private long windowMs;

    @Value("${security.rate-limit.auth.cleanup-interval-ms:300000}")
    private long cleanupIntervalMs;

    private final Map<String, RateEntry> attempts = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor = Executors.newSingleThreadScheduledExecutor();

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        if (!enabled) {
            return;
        }
        // 启动定期清理任务
        cleanupExecutor.scheduleAtFixedRate(this::cleanupExpiredEntries,
            cleanupIntervalMs, cleanupIntervalMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public void destroy() {
        cleanupExecutor.shutdown();
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        if (!enabled) {
            chain.doFilter(request, response);
            return;
        }

        String method = req.getMethod();
        String path = req.getRequestURI();

        // 仅限流登录和注册的 POST 请求
        if (!"POST".equalsIgnoreCase(method)
                || (!path.startsWith("/api/auth/login") && !path.startsWith("/api/auth/register"))) {
            chain.doFilter(request, response);
            return;
        }

        long now = System.currentTimeMillis();
        String key = getClientIp(req) + "|" + path;
        RateEntry entry = attempts.compute(key, (k, v) -> {
            if (v == null || now - v.windowStart > windowMs) {
                return new RateEntry(now, new AtomicInteger(1));
            }
            v.count.incrementAndGet();
            return v;
        });

        if (entry.count.get() > maxAttempts) {
            HttpServletResponse res = (HttpServletResponse) response;
            res.setStatus(429);
            res.setContentType("application/json;charset=UTF-8");
            long retryAfterSeconds = Math.max(1L, (windowMs - (now - entry.windowStart) + 999L) / 1000L);
            res.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            res.getWriter().write("{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    /**
     * 清理过期的限流记录，防止内存泄漏
     */
    private void cleanupExpiredEntries() {
        long now = System.currentTimeMillis();
        attempts.entrySet().removeIf(entry ->
            now - entry.getValue().windowStart > windowMs * 2); // 保留2倍窗口时间
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty()) ip = request.getRemoteAddr();
        if (ip != null && ip.contains(",")) ip = ip.split(",")[0].trim();
        return ip;
    }

    private static class RateEntry {
        final long windowStart;
        final AtomicInteger count;
        RateEntry(long windowStart, AtomicInteger count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
