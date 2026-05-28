package com.projectpilot.service.cache;

import com.projectpilot.entity.Project;
import com.projectpilot.mapper.ProjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProjectCacheService {
    private final ProjectMapper projectMapper;

    @Cacheable(cacheNames = "project", key = "#id")
    public Project getProjectById(Long id) {
        return projectMapper.selectById(id);
    }

    @CacheEvict(cacheNames = "project", key = "#id")
    public void evictProjectById(Long id) {
        // No-op. Cache eviction handled by annotation.
    }
}
