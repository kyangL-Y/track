package com.projectpilot.service;

import com.projectpilot.entity.ProjectHealthMetrics;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface ProjectHealthService extends IService<ProjectHealthMetrics> {

    /**
     * 计算项目健康度
     */
    ProjectHealthMetrics calculateProjectHealth(Long projectId);

    /**
     * 仅计算项目健康度（不落库），用于缓存复用。
     */
    ProjectHealthMetrics computeProjectHealth(Long projectId);

    /**
     * 获取项目健康度历史
     */
    List<ProjectHealthMetrics> getProjectHealthHistory(Long projectId, int days);

    /**
     * 获取所有项目的健康度概览
     */
    Map<String, Object> getAllProjectsHealthOverview();

    /**
     * AI预测项目风险
     */
    Map<String, Object> predictProjectRisks(Long projectId);

    /**
     * 获取健康度建议
     */
    List<String> getHealthRecommendations(Long projectId);

    /**
     * 批量计算所有项目健康度
     */
    void batchCalculateAllProjectsHealth();

    /**
     * 获取健康度趋势
     */
    Map<String, Object> getHealthTrend(Long projectId, int period);

    /**
     * 设置健康度阈值
     */
    void setHealthThresholds(Long projectId, Map<String, BigDecimal> thresholds);

    /**
     * 获取健康度配置
     */
    Map<String, Object> getHealthConfig(Long projectId);
}
