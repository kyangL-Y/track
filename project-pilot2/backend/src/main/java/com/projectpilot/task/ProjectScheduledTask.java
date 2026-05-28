package com.projectpilot.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.projectpilot.entity.Project;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.service.HealthScoreService;
import com.projectpilot.service.cache.ProjectCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 项目定时任务
 *
 * 功能：
 * 1. 每日自动检测延期项目（进行中 → 延期）
 * 2. 每日更新项目健康分
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectScheduledTask {

    private final ProjectMapper projectMapper;
    private final HealthScoreService healthScoreService;
    private final ProjectCacheService projectCacheService;

    /**
     * 每天凌晨 1 点检测延期项目
     * 规则：end_date < 当前日期 且 status = '进行中' → 状态变为 '延期'
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void checkOverdueProjects() {
        log.info("开始检测延期项目...");

        LocalDate today = LocalDate.now();

        // 查找所有进行中且已过期的项目
        LambdaQueryWrapper<Project> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Project::getStatus, "进行中")
                .lt(Project::getEndDate, today)
                .isNotNull(Project::getEndDate);

        List<Project> overdueProjects = projectMapper.selectList(queryWrapper);

        if (overdueProjects.isEmpty()) {
            log.info("没有检测到延期项目");
            return;
        }

        log.info("检测到 {} 个延期项目，开始更新状态...", overdueProjects.size());

        // 批量更新状态为延期
        LambdaUpdateWrapper<Project> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Project::getStatus, "进行中")
                .lt(Project::getEndDate, today)
                .isNotNull(Project::getEndDate)
                .set(Project::getStatus, "延期");

        int updated = projectMapper.update(null, updateWrapper);
        log.info("已将 {} 个项目状态更新为延期", updated);

        // 记录延期项目详情
        for (Project project : overdueProjects) {
            log.info("项目延期: id={}, name={}, endDate={}",
                    project.getId(), project.getName(), project.getEndDate());
            projectCacheService.evictProjectById(project.getId());
        }
    }

    /**
     * 每天凌晨 2 点更新所有进行中项目的健康分
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void updateHealthScores() {
        log.info("开始更新项目健康分...");
        healthScoreService.updateAllProjectsHealthScore();
    }
}
