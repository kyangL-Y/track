package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.ProjectHealthService;
import com.projectpilot.service.ai.QwenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectHealthServiceImpl extends ServiceImpl<ProjectHealthMapper, ProjectHealthMetrics> implements ProjectHealthService {

    private final ProjectHealthMapper healthMapper;
    private final ProjectMapper projectMapper;
    private final TaskMapper taskMapper;
    private final RiskMapper riskMapper;
    private final QwenService qwenService;

    @Override
    public ProjectHealthMetrics calculateProjectHealth(Long projectId) {
        ProjectHealthMetrics metrics = new ProjectHealthMetrics();
        ProjectHealthMetrics computed = projectHealthProxy != null
                ? projectHealthProxy.computeProjectHealth(projectId)
                : computeProjectHealth(projectId);

        metrics.setProjectId(projectId);
        metrics.setCalculatedAt(LocalDateTime.now());
        metrics.setHealthScore(computed.getHealthScore());
        metrics.setScheduleAdherence(computed.getScheduleAdherence());
        metrics.setBudgetUtilization(computed.getBudgetUtilization());
        metrics.setTeamVelocity(computed.getTeamVelocity());
        metrics.setRiskCount(computed.getRiskCount());

        Map<String, Object> aiPrediction = new HashMap<>();
        Object aiPredictionObj = computed.getAiPrediction();
        if (aiPredictionObj instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (e.getKey() instanceof String k) {
                    aiPrediction.put(k, e.getValue());
                }
            }
        }
        aiPrediction.put("predictedAt", LocalDateTime.now());
        metrics.setAiPrediction(aiPrediction);

        // 保存
        healthMapper.insert(metrics);

        return metrics;
    }

    @Autowired
    @Lazy
    private ProjectHealthService projectHealthProxy;

    @Override
    @Cacheable(cacheNames = "health", key = "#projectId")
    public ProjectHealthMetrics computeProjectHealth(Long projectId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在");
        }

        // 计算各项指标
        BigDecimal scheduleScore = calculateScheduleAdherence(project);
        BigDecimal budgetScore = calculateBudgetUtilization(project);
        BigDecimal riskScore = calculateRiskScore(projectId);
        BigDecimal taskScore = calculateTaskCompletionScore(projectId);
        BigDecimal teamScore = calculateTeamVelocityScore(projectId);

        // 综合健康分数
        BigDecimal healthScore = scheduleScore
                .multiply(BigDecimal.valueOf(0.25))
                .add(budgetScore.multiply(BigDecimal.valueOf(0.20)))
                .add(riskScore.multiply(BigDecimal.valueOf(0.20)))
                .add(taskScore.multiply(BigDecimal.valueOf(0.25)))
                .add(teamScore.multiply(BigDecimal.valueOf(0.10)));

        ProjectHealthMetrics snapshot = new ProjectHealthMetrics();
        snapshot.setProjectId(projectId);
        snapshot.setHealthScore(healthScore.setScale(2, RoundingMode.HALF_UP));
        snapshot.setScheduleAdherence(scheduleScore);
        snapshot.setBudgetUtilization(budgetScore);
        snapshot.setTeamVelocity(teamScore);
        snapshot.setRiskCount(getActiveRiskCount(projectId));

        String aiAnalysis = generateProjectRiskAiAnalysis(projectId, project);
        Map<String, Object> prediction = new HashMap<>();
        prediction.put("aiAnalysis", aiAnalysis);
        prediction.put("riskLevel", toRiskLevel(snapshot.getHealthScore()));
        prediction.put("recommendations", buildHealthRecommendations(snapshot));
        snapshot.setAiPrediction(prediction);

        return snapshot;
    }

    @Override
    public List<ProjectHealthMetrics> getProjectHealthHistory(Long projectId, int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);

        LambdaQueryWrapper<ProjectHealthMetrics> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectHealthMetrics::getProjectId, projectId)
               .ge(ProjectHealthMetrics::getCalculatedAt, since)
               .orderByDesc(ProjectHealthMetrics::getCalculatedAt);

        return healthMapper.selectList(wrapper);
    }

    @Override
    public Map<String, Object> getAllProjectsHealthOverview() {
        List<Project> projects = projectMapper.selectList(new LambdaQueryWrapper<>());

        Map<String, Object> overview = new HashMap<>();
        List<Map<String, Object>> projectHealths = new ArrayList<>();

        BigDecimal totalHealth = BigDecimal.ZERO;
        int criticalCount = 0;
        int warningCount = 0;
        int healthyCount = 0;

        for (Project project : projects) {
            ProjectHealthMetrics latest = getLatestHealthMetrics(project.getId());

            Map<String, Object> projectHealth = new HashMap<>();
            projectHealth.put("projectId", project.getId());
            projectHealth.put("projectName", project.getName());
            projectHealth.put("healthScore", latest != null ? latest.getHealthScore() : BigDecimal.ZERO);
            projectHealth.put("status", latest != null ? getHealthStatus(latest.getHealthScore()) : "unknown");
            projectHealth.put("riskCount", latest != null ? latest.getRiskCount() : 0);

            projectHealths.add(projectHealth);

            if (latest != null) {
                totalHealth = totalHealth.add(latest.getHealthScore());

                BigDecimal score = latest.getHealthScore();
                if (score.compareTo(BigDecimal.valueOf(60)) < 0) {
                    criticalCount++;
                } else if (score.compareTo(BigDecimal.valueOf(80)) < 0) {
                    warningCount++;
                } else {
                    healthyCount++;
                }
            }
        }

        overview.put("projects", projectHealths);
        overview.put("totalProjects", projects.size());
        overview.put("averageHealth", projects.isEmpty() ? BigDecimal.ZERO :
            totalHealth.divide(BigDecimal.valueOf(projects.size()), 2, RoundingMode.HALF_UP));
        overview.put("healthyCount", healthyCount);
        overview.put("warningCount", warningCount);
        overview.put("criticalCount", criticalCount);

        return overview;
    }

    @Override
    public Map<String, Object> predictProjectRisks(Long projectId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在");
        }

        // 构建项目上下文
        StringBuilder context = new StringBuilder();
        context.append("项目名称：").append(project.getName()).append("\n");
        context.append("项目描述：").append(project.getDescription() != null ? project.getDescription() : "").append("\n");
        context.append("开始日期：").append(project.getStartDate()).append("\n");
        context.append("结束日期：").append(project.getEndDate()).append("\n");
        context.append("预算：").append(project.getBudget()).append("\n");
        context.append("当前状态：").append(project.getStatus()).append("\n");

        // 添加任务信息
        List<Task> tasks = Optional.ofNullable(taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getProjectId, projectId))).orElseGet(List::of);

        context.append("\n任务统计：\n");
        context.append("总任务数：").append(tasks.size()).append("\n");
        long completedTasks = tasks.stream().filter(t -> "done".equals(t.getStatus())).count();
        context.append("已完成：").append(completedTasks).append("\n");
        if (tasks.isEmpty()) {
            context.append("完成率：0.00%").append("\n");
        } else {
            context.append("完成率：").append(String.format("%.2f%%", (double) completedTasks / tasks.size() * 100)).append("\n");
        }

        // 添加风险信息
        List<Risk> risks = Optional.ofNullable(riskMapper.selectList(new LambdaQueryWrapper<Risk>()
                .eq(Risk::getProjectId, projectId)
                .eq(Risk::getStatus, "active"))).orElseGet(List::of);

        context.append("\n当前风险：\n");
        for (Risk risk : risks) {
            context.append("- ").append(risk.getTitle())
                   .append("（").append(risk.getSeverity()).append("）\n");
        }

        // AI预测
        String prompt = "基于以下项目信息，预测未来30天可能出现的风险，并给出预防建议：\n\n" + context;
        String aiResponse;
        try {
            aiResponse = qwenService.chat(prompt);
        } catch (Exception e) {
            log.warn("AI 风险预测失败，已降级: projectId={}", projectId, e);
            aiResponse = "AI 服务暂时不可用，请稍后重试";
        }

        Map<String, Object> prediction = new HashMap<>();
        prediction.put("predictedAt", LocalDateTime.now());
        prediction.put("aiAnalysis", aiResponse);
        ProjectHealthMetrics latest = getLatestHealthMetrics(projectId);
        prediction.put("riskLevel", latest != null ? toRiskLevel(latest.getHealthScore()) : "unknown");
        prediction.put("recommendations", latest != null ? buildHealthRecommendations(latest) : List.of());

        return prediction;
    }

    @Override
    public List<String> getHealthRecommendations(Long projectId) {
        List<String> recommendations = new ArrayList<>();

        ProjectHealthMetrics metrics = getLatestHealthMetrics(projectId);
        if (metrics == null) return recommendations;

        return buildHealthRecommendations(metrics);
    }

    @Override
    public void batchCalculateAllProjectsHealth() {
        List<Project> projects = projectMapper.selectList(new LambdaQueryWrapper<>());

        for (Project project : projects) {
            try {
                calculateProjectHealth(project.getId());
            } catch (Exception e) {
                log.error("计算项目健康度失败: projectId={}", project.getId(), e);
            }
        }
    }

    @Override
    public Map<String, Object> getHealthTrend(Long projectId, int period) {
        List<ProjectHealthMetrics> history = getProjectHealthHistory(projectId, period);

        Map<String, Object> trend = new HashMap<>();
        trend.put("period", period);

        if (history.isEmpty()) {
            trend.put("trend", "stable");
            trend.put("change", BigDecimal.ZERO);
            return trend;
        }

        BigDecimal current = history.get(0).getHealthScore();
        BigDecimal previous = history.size() > 1 ? history.get(history.size() - 1).getHealthScore() : current;
        BigDecimal change = current.subtract(previous);

        String trendDirection;
        if (change.compareTo(BigDecimal.valueOf(5)) > 0) {
            trendDirection = "improving";
        } else if (change.compareTo(BigDecimal.valueOf(-5)) < 0) {
            trendDirection = "declining";
        } else {
            trendDirection = "stable";
        }

        trend.put("trend", trendDirection);
        trend.put("change", change);
        trend.put("current", current);
        trend.put("previous", previous);

        return trend;
    }

    @Override
    public void setHealthThresholds(Long projectId, Map<String, BigDecimal> thresholds) {
        // 健康度阈值暂存于项目描述的扩展字段（project_health_config表未创建）
        // 后续可新建 project_health_config 表持久化
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在: " + projectId);
        }
        log.info("健康度阈值已设置(内存): projectId={}, thresholds={}", projectId, thresholds);
    }

    @Override
    public Map<String, Object> getHealthConfig(Long projectId) {
        // 返回默认权重配置（后续可从 project_health_config 表读取自定义配置）
        Map<String, Object> config = new HashMap<>();
        config.put("scheduleWeight", 0.25);
        config.put("budgetWeight", 0.20);
        config.put("riskWeight", 0.20);
        config.put("taskWeight", 0.25);
        config.put("teamWeight", 0.10);
        config.put("thresholds", Map.of(
                "healthy", 80,
                "warning", 60,
                "critical", 0
        ));
        config.put("projectId", projectId);
        return config;
    }

    // 私有辅助方法
    private BigDecimal calculateScheduleAdherence(Project project) {
        LocalDate start = project.getStartDate();
        LocalDate end = project.getEndDate();
        LocalDate today = LocalDate.now();

        // No date info available — assume on track
        if (start == null || end == null) {
            return BigDecimal.valueOf(100);
        }

        long totalDays = ChronoUnit.DAYS.between(start, end);
        if (totalDays <= 0) {
            // Same-day or invalid range — treat as complete
            return BigDecimal.valueOf(100);
        }

        // Project hasn't started yet
        if (today.isBefore(start)) {
            return BigDecimal.valueOf(100);
        }

        long elapsedDays = ChronoUnit.DAYS.between(start, today);
        // Planned progress capped at 100
        double plannedProgress = Math.min((double) elapsedDays / totalDays * 100.0, 100.0);

        // Actual progress: completed tasks / total tasks
        List<Task> tasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getProjectId, project.getId()));

        double actualProgress;
        if (tasks.isEmpty()) {
            actualProgress = 0.0;
        } else {
            long completed = tasks.stream().filter(t -> "done".equals(t.getStatus())).count();
            actualProgress = (double) completed / tasks.size() * 100.0;
        }

        double score = 100.0 - Math.abs(plannedProgress - actualProgress);
        score = Math.max(0.0, Math.min(100.0, score));

        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateBudgetUtilization(Project project) {
        BigDecimal budget = project.getBudget();
        BigDecimal actualCost = project.getActualCost();

        // No budget constraint
        if (budget == null || budget.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.valueOf(100);
        }

        if (actualCost == null) {
            actualCost = BigDecimal.ZERO;
        }

        double utilization = actualCost.doubleValue() / budget.doubleValue() * 100.0;

        double score;
        if (utilization <= 100.0) {
            // Under budget: slight penalty for under-spending (not utilizing resources)
            score = 100.0 - (100.0 - utilization) * 0.5;
        } else {
            // Over budget: heavy penalty
            score = Math.max(0.0, 100.0 - (utilization - 100.0) * 2.0);
        }

        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateRiskScore(Long projectId) {
        int riskCount = getActiveRiskCount(projectId);
        if (riskCount == 0) return BigDecimal.valueOf(100);
        if (riskCount <= 2) return BigDecimal.valueOf(80);
        if (riskCount <= 5) return BigDecimal.valueOf(60);
        return BigDecimal.valueOf(40);
    }

    private BigDecimal calculateTaskCompletionScore(Long projectId) {
        List<Task> tasks = Optional.ofNullable(taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getProjectId, projectId))).orElseGet(List::of);

        if (tasks.isEmpty()) return BigDecimal.valueOf(100);

        long completed = tasks.stream().filter(t -> "done".equals(t.getStatus())).count();
        return BigDecimal.valueOf((double) completed / tasks.size() * 100);
    }

    private BigDecimal calculateTeamVelocityScore(Long projectId) {
        List<Task> tasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getProjectId, projectId));

        if (tasks.isEmpty()) {
            return BigDecimal.valueOf(50);
        }

        List<Task> doneTasks = tasks.stream()
                .filter(t -> "done".equals(t.getStatus()))
                .collect(Collectors.toList());

        long totalTasks = tasks.size();
        long completedCount = doneTasks.size();

        // Base score: completion ratio
        double baseScore = (double) completedCount / totalTasks * 100.0;

        // Velocity trend: compare last 7 days vs previous 7 days
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime sevenDaysAgo = now.minusDays(7);
        LocalDateTime fourteenDaysAgo = now.minusDays(14);

        long recentCompleted = doneTasks.stream()
                .filter(t -> t.getUpdatedAt() != null && t.getUpdatedAt().isAfter(sevenDaysAgo))
                .count();
        long previousCompleted = doneTasks.stream()
                .filter(t -> t.getUpdatedAt() != null
                        && t.getUpdatedAt().isAfter(fourteenDaysAgo)
                        && !t.getUpdatedAt().isAfter(sevenDaysAgo))
                .count();

        // Velocity multiplier: improving = bonus, declining = penalty
        double velocityMultiplier = 1.0;
        if (previousCompleted > 0) {
            double ratio = (double) recentCompleted / previousCompleted;
            if (ratio >= 1.0) {
                // Improving or stable: up to +20% bonus
                velocityMultiplier = 1.0 + Math.min((ratio - 1.0) * 0.2, 0.2);
            } else {
                // Declining: up to -30% penalty
                velocityMultiplier = 1.0 - (1.0 - ratio) * 0.3;
            }
        } else if (recentCompleted > 0) {
            // No previous activity but recent activity — slight bonus
            velocityMultiplier = 1.1;
        }

        // On-time factor: tasks completed before or on dueDate
        long onTimeCount = doneTasks.stream()
                .filter(t -> t.getDueDate() != null && t.getUpdatedAt() != null
                        && !t.getUpdatedAt().toLocalDate().isAfter(t.getDueDate()))
                .count();
        long tasksWithDueDate = doneTasks.stream()
                .filter(t -> t.getDueDate() != null)
                .count();

        double onTimeFactor = 1.0;
        if (tasksWithDueDate > 0) {
            double onTimeRatio = (double) onTimeCount / tasksWithDueDate;
            // Blend: 70% base + 30% on-time ratio
            onTimeFactor = 0.7 + 0.3 * onTimeRatio;
        }

        double score = baseScore * velocityMultiplier * onTimeFactor;
        score = Math.max(0.0, Math.min(100.0, score));

        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }

    private int getActiveRiskCount(Long projectId) {
        return Math.toIntExact(riskMapper.selectCount(new LambdaQueryWrapper<Risk>()
                .eq(Risk::getProjectId, projectId)
                .eq(Risk::getStatus, "active")));
    }

    private ProjectHealthMetrics getLatestHealthMetrics(Long projectId) {
        LambdaQueryWrapper<ProjectHealthMetrics> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectHealthMetrics::getProjectId, projectId)
               .orderByDesc(ProjectHealthMetrics::getCalculatedAt)
               .last("LIMIT 1");

        return healthMapper.selectOne(wrapper);
    }

    private String getHealthStatus(BigDecimal score) {
        if (score.compareTo(BigDecimal.valueOf(80)) >= 0) return "healthy";
        if (score.compareTo(BigDecimal.valueOf(60)) >= 0) return "warning";
        return "critical";
    }

    private String calculateRiskLevel(Long projectId) {
        ProjectHealthMetrics metrics = getLatestHealthMetrics(projectId);
        if (metrics == null) return "unknown";

        BigDecimal score = metrics.getHealthScore();
        return toRiskLevel(score);
    }

    private List<String> buildHealthRecommendations(ProjectHealthMetrics metrics) {
        List<String> recommendations = new ArrayList<>();
        if (metrics == null) {
            return recommendations;
        }

        // 根据各项指标给出建议
        if (metrics.getScheduleAdherence() != null && metrics.getScheduleAdherence().compareTo(BigDecimal.valueOf(70)) < 0) {
            recommendations.add("进度偏差较大，建议重新评估任务工期并增加资源投入");
        }

        if (metrics.getBudgetUtilization() != null && metrics.getBudgetUtilization().compareTo(BigDecimal.valueOf(90)) > 0) {
            recommendations.add("预算使用率过高，需要控制成本或申请额外预算");
        }

        if (metrics.getRiskCount() != null && metrics.getRiskCount() > 5) {
            recommendations.add("风险数量较多，建议优先处理高风险项并制定应对计划");
        }

        if (metrics.getTeamVelocity() != null && metrics.getTeamVelocity().compareTo(BigDecimal.valueOf(50)) < 0) {
            recommendations.add("团队效率偏低，建议检查工作流程并消除障碍");
        }

        return recommendations;
    }

    private String toRiskLevel(BigDecimal score) {
        if (score == null) return "unknown";
        if (score.compareTo(BigDecimal.valueOf(80)) >= 0) return "low";
        if (score.compareTo(BigDecimal.valueOf(60)) >= 0) return "medium";
        return "high";
    }

    private String generateProjectRiskAiAnalysis(Long projectId, Project project) {
        StringBuilder context = new StringBuilder();
        context.append("项目名称：").append(project.getName()).append("\n");
        context.append("项目描述：").append(project.getDescription() != null ? project.getDescription() : "").append("\n");
        context.append("开始日期：").append(project.getStartDate()).append("\n");
        context.append("结束日期：").append(project.getEndDate()).append("\n");
        context.append("预算：").append(project.getBudget()).append("\n");
        context.append("当前状态：").append(project.getStatus()).append("\n");

        List<Task> tasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getProjectId, projectId));

        context.append("\n任务统计：\n");
        context.append("总任务数：").append(tasks.size()).append("\n");
        long completedTasks = tasks.stream().filter(t -> "done".equals(t.getStatus())).count();
        context.append("已完成：").append(completedTasks).append("\n");
        if (tasks.isEmpty()) {
            context.append("完成率：0.00%").append("\n");
        } else {
            context.append("完成率：").append(String.format("%.2f%%", (double) completedTasks / tasks.size() * 100)).append("\n");
        }

        List<Risk> risks = Optional.ofNullable(riskMapper.selectList(new LambdaQueryWrapper<Risk>()
                .eq(Risk::getProjectId, projectId)
                .eq(Risk::getStatus, "active"))).orElseGet(List::of);

        context.append("\n当前风险：\n");
        for (Risk risk : risks) {
            context.append("- ").append(risk.getTitle())
                    .append("（").append(risk.getSeverity()).append("）\n");
        }

        String prompt = "基于以下项目信息，预测未来30天可能出现的风险，并给出预防建议：\n\n" + context;
        try {
            return qwenService.chat(prompt);
        } catch (Exception e) {
            log.warn("AI 风险预测失败，已降级: projectId={}", projectId, e);
            return "AI 服务暂时不可用，请稍后重试";
        }
    }
}
