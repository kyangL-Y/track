package com.projectpilot.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Dev-only SPA fallback: for non-API GET routes, forward to /index.html so
 * frontend (served from ../frontend/dist) can handle client-side routing.
 */
@Component
@Profile("dev")
public class SpaFallbackFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String method = request.getMethod();
        String path = request.getRequestURI();

        // Only handle browser navigations.
        if (!"GET".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (path == null || path.isEmpty() || "/".equals(path)) {
            request.getRequestDispatcher("/index.html").forward(request, response);
            return;
        }

        // Never intercept API/WebSocket endpoints.
        if (path.startsWith("/api/") || path.startsWith("/ws") || "/api".equals(path) || "/ws".equals(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip actual files (assets) such as *.js, *.css, *.png, etc.
        if (path.contains(".")) {
            filterChain.doFilter(request, response);
            return;
        }

        request.getRequestDispatcher("/index.html").forward(request, response);
    }
}

