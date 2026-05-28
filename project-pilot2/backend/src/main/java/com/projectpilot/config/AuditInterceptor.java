package com.projectpilot.config;

import com.projectpilot.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuditInterceptor implements HandlerInterceptor {

    private final AuditLogService auditLogService;

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        String method = request.getMethod();
        // 仅审计写操作
        if (!"POST".equals(method) && !"PUT".equals(method) && !"DELETE".equals(method)) return;
        // 跳过非成功响应
        if (response.getStatus() >= 400) return;

        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = (auth != null && auth.isAuthenticated()) ? auth.getName() : "anonymous";

            String path = request.getRequestURI();
            String ip = getClientIp(request);
            String ua = request.getHeader("User-Agent");

            auditLogService.log(null, username, method + " " + path, extractEntity(path), null, null, ip, ua);
        } catch (Exception ignored) {
            // 审计不应影响业务
        }
    }

    private String extractEntity(String path) {
        // /api/xxx/... -> xxx
        if (path != null && path.startsWith("/api/")) {
            String[] parts = path.substring(5).split("/");
            if (parts.length > 0) return parts[0];
        }
        return "unknown";
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty()) ip = request.getRemoteAddr();
        if (ip != null && ip.contains(",")) ip = ip.split(",")[0].trim();
        return ip;
    }
}
