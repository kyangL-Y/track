package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.ProjectHealthMetrics;
import com.projectpilot.service.ProjectHealthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/health")
@RequiredArgsConstructor
@Tag(name = "项目健康度", description = "项目健康分计算与监控")
public class ProjectHealthController {

    private final ProjectHealthService healthService;

    /**
     * 计算项目健康度
     */
    @PostMapping("/calculate/{projectId}")
    public Result<ProjectHealthMetrics> calculateProjectHealth(@PathVariable Long projectId) {
        ProjectHealthMetrics metrics = healthService.calculateProjectHealth(projectId);
        return Result.success(metrics);
    }

    /**
     * 获取项目健康度历史
     */
    @GetMapping("/history/{projectId}")
    public Result<List<ProjectHealthMetrics>> getProjectHealthHistory(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "30") int days) {
        List<ProjectHealthMetrics> history = healthService.getProjectHealthHistory(projectId, days);
        return Result.success(history);
    }

    /**
     * 获取所有项目的健康度概览
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> getAllProjectsHealthOverview() {
        Map<String, Object> overview = healthService.getAllProjectsHealthOverview();
        return Result.success(overview);
    }

    /**
     * AI预测项目风险
     */
    @GetMapping("/predict/{projectId}")
    public Result<Map<String, Object>> predictProjectRisks(@PathVariable Long projectId) {
        Map<String, Object> prediction = healthService.predictProjectRisks(projectId);
        return Result.success(prediction);
    }

    /**
     * 获取健康度建议
     */
    @GetMapping("/recommendations/{projectId}")
    public Result<List<String>> getHealthRecommendations(@PathVariable Long projectId) {
        List<String> recommendations = healthService.getHealthRecommendations(projectId);
        return Result.success(recommendations);
    }

    /**
     * 批量计算所有项目健康度
     */
    @PostMapping("/batch-calculate")
    public Result<?> batchCalculateAllProjectsHealth() {
        healthService.batchCalculateAllProjectsHealth();
        return Result.success();
    }

    /**
     * 获取健康度趋势
     */
    @GetMapping("/trend/{projectId}")
    public Result<Map<String, Object>> getHealthTrend(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "30") int period) {
        Map<String, Object> trend = healthService.getHealthTrend(projectId, period);
        return Result.success(trend);
    }

    /**
     * 设置健康度阈值
     */
    @PostMapping("/thresholds/{projectId}")
    public Result<?> setHealthThresholds(
            @PathVariable Long projectId,
            @RequestBody Map<String, BigDecimal> thresholds) {
        healthService.setHealthThresholds(projectId, thresholds);
        return Result.success();
    }

    /**
     * 获取健康度配置
     */
    @GetMapping("/config/{projectId}")
    public Result<Map<String, Object>> getHealthConfig(@PathVariable Long projectId) {
        Map<String, Object> config = healthService.getHealthConfig(projectId);
        return Result.success(config);
    }
}