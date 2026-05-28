package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.Project;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.service.HealthScoreService;
import com.projectpilot.service.cache.ProjectCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 健康分计算服务
 *
 * 计算规则（根据需求文档附录 C）：
 * - 进度偏差（40%）：当前日期超过预计进度 10% 扣 10 分，超过 30% 扣 30 分
 * - 预算消耗（30%）：实际支出超预算 10% 扣 15 分，超 20% 扣 30 分
 * - 风险数量（20%）：每个未解决的高风险项扣 5 分，最多扣 20 分
 * - 更新频率（10%）：超过 7 天未更新扣 5 分，超过 14 天扣 10 分
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HealthScoreServiceImpl implements HealthScoreService {

    private final ProjectMapper projectMapper;
    private final ProjectCacheService projectCacheService;

    // 权重常量
    private static final int BASE_SCORE = 100;
    private static final int MAX_PROGRESS_DEDUCTION = 30;
    private static final int MAX_BUDGET_DEDUCTION = 30;
    private static final int MAX_RISK_DEDUCTION = 20;
    private static final int MAX_UPDATE_DEDUCTION = 10;

    @Override
    public int calculateHealthScore(Project project) {
        int deduction = 0;

        // 1. 进度偏差计算（40%权重，最多扣30分）
        deduction += calculateProgressDeduction(project);

        // 2. 预算消耗计算（30%权重，最多扣30分）
        deduction += calculateBudgetDeduction(project);

        // 3. 风险数量计算（20%权重，最多扣20分）
        deduction += calculateRiskDeduction(project);

        // 4. 更新频率计算（10%权重，最多扣10分）
        deduction += calculateUpdateFrequencyDeduction(project);

        int score = BASE_SCORE - deduction;
        return Math.max(0, Math.min(100, score));
    }

    @Override
    public void updateAllProjectsHealthScore() {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getStatus, "进行中");

        List<Project> projects = projectMapper.selectList(wrapper);
        log.info("开始更新 {} 个进行中项目的健康分", projects.size());

        for (Project project : projects) {
            int newScore = calculateHealthScore(project);
            if (!Integer.valueOf(newScore).equals(project.getHealthScore())) {
                int oldScore = project.getHealthScore() != null ? project.getHealthScore() : 0;
                project.setHealthScore(newScore);
                projectMapper.updateById(project);
                projectCacheService.evictProjectById(project.getId());
                log.debug("项目 {} 健康分更新: {} -> {}", project.getId(), oldScore, newScore);
            }
        }

        log.info("健康分更新完成");
    }

    /**
     * 计算进度偏差扣分（最多扣30分）
     */
    private int calculateProgressDeduction(Project project) {
        if (project.getStartDate() == null || project.getEndDate() == null) {
            return 0;
        }

        LocalDate now = LocalDate.now();
        LocalDate startDate = project.getStartDate();
        LocalDate endDate = project.getEndDate();

        // 如果还没开始
        if (now.isBefore(startDate)) {
            return 0;
        }

        long totalDays = ChronoUnit.DAYS.between(startDate, endDate);
        if (totalDays <= 0) {
            return 0;
        }

        long elapsedDays = ChronoUnit.DAYS.between(startDate, now);
        double progressRatio = (double) elapsedDays / totalDays;

        // 计算偏差：如果当前时间超过了计划进度
        if (progressRatio > 1.0) {
            // 已超期
            double overdue = progressRatio - 1.0;
            if (overdue > 0.3) {
                return MAX_PROGRESS_DEDUCTION;  // 超过 30% 扣 30 分
            } else if (overdue > 0.1) {
                return 10;  // 超过 10% 扣 10 分
            }
        }

        return 0;
    }

    /**
     * 计算预算消耗扣分（最多扣30分）
     */
    private int calculateBudgetDeduction(Project project) {
        if (project.getBudget() == null || project.getActualCost() == null) {
            return 0;
        }

        BigDecimal budget = project.getBudget();
        BigDecimal actualCost = project.getActualCost();

        if (budget.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }

        // 计算超支比例
        BigDecimal overBudget = actualCost.subtract(budget);
        if (overBudget.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;  // 未超支
        }

        double overBudgetRatio = overBudget.doubleValue() / budget.doubleValue();

        if (overBudgetRatio > 0.2) {
            return MAX_BUDGET_DEDUCTION;  // 超支 20% 以上扣 30 分
        } else if (overBudgetRatio > 0.1) {
            return 15;  // 超支 10% 以上扣 15 分
        }

        return 0;
    }

    /**
     * 计算风险数量扣分（每个风险扣5分，最多扣20分）
     */
    private int calculateRiskDeduction(Project project) {
        if (project.getRiskCount() == null || project.getRiskCount() <= 0) {
            return 0;
        }

        int riskCount = project.getRiskCount();
        int deduction = riskCount * 5;  // 每个风险扣 5 分

        return Math.min(deduction, MAX_RISK_DEDUCTION);
    }

    /**
     * 计算更新频率扣分（最多扣10分）
     */
    private int calculateUpdateFrequencyDeduction(Project project) {
        if (project.getUpdatedAt() == null) {
            return MAX_UPDATE_DEDUCTION;
        }

        LocalDate lastUpdate = project.getUpdatedAt().toLocalDate();
        LocalDate now = LocalDate.now();
        long daysSinceUpdate = ChronoUnit.DAYS.between(lastUpdate, now);

        if (daysSinceUpdate > 14) {
            return MAX_UPDATE_DEDUCTION;  // 超过 14 天扣 10 分
        } else if (daysSinceUpdate > 7) {
            return 5;   // 超过 7 天扣 5 分
        }

        return 0;
    }
}
