package com.projectpilot.service;

import com.projectpilot.config.CacheConfig;
import com.projectpilot.service.cache.ProjectCacheService;
import com.projectpilot.service.impl.ProjectHealthServiceImpl;
import com.projectpilot.service.impl.ProjectServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.interceptor.CacheErrorHandler;

import static org.junit.jupiter.api.Assertions.*;

class CacheConfigTest {

    @Test
    void cacheAnnotations_present() throws Exception {
        Cacheable projectCacheable = ProjectCacheService.class
                .getMethod("getProjectById", Long.class)
                .getAnnotation(Cacheable.class);
        assertNotNull(projectCacheable);
        assertArrayEquals(new String[]{"project"}, projectCacheable.cacheNames());
        assertEquals("#id", projectCacheable.key());

        CacheEvict projectEvict = ProjectServiceImpl.class
                .getMethod("updateProject",
                        Long.class,
                        com.projectpilot.dto.ProjectCreateRequest.class,
                        Long.class)
                .getAnnotation(CacheEvict.class);
        assertNotNull(projectEvict);
        assertArrayEquals(new String[]{"project"}, projectEvict.cacheNames());
        assertEquals("#id", projectEvict.key());

        Cacheable healthCacheable = ProjectHealthServiceImpl.class
                .getMethod("computeProjectHealth", Long.class)
                .getAnnotation(Cacheable.class);
        assertNotNull(healthCacheable);
        assertArrayEquals(new String[]{"health"}, healthCacheable.cacheNames());
        assertEquals("#projectId", healthCacheable.key());
    }

    @Test
    void cacheErrorHandler_doesNotThrow() {
        CacheErrorHandler handler = new CacheConfig(null).errorHandler();
        assertDoesNotThrow(() -> handler.handleCacheGetError(new RuntimeException("x"), null, "k"));
        assertDoesNotThrow(() -> handler.handleCachePutError(new RuntimeException("x"), null, "k", "v"));
        assertDoesNotThrow(() -> handler.handleCacheEvictError(new RuntimeException("x"), null, "k"));
        assertDoesNotThrow(() -> handler.handleCacheClearError(new RuntimeException("x"), null));
    }
}
