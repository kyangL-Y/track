package com.projectpilot.service;

import com.projectpilot.entity.Project;

public interface HealthScoreService {
    /**
     * 计算项目健康分
     */
    int calculateHealthScore(Project project);

    /**
     * 批量更新所有项目的健康分
     */
    void updateAllProjectsHealthScore();
}
