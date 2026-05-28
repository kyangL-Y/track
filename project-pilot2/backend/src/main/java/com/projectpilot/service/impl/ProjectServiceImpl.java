package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.ProjectCreateRequest;
import com.projectpilot.entity.AiSuggestion;
import com.projectpilot.entity.Project;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.AiSuggestionMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.mapper.TaskMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.CosService;
import com.projectpilot.service.SmartTableDataSyncService;
import com.projectpilot.service.ProjectService;
import com.projectpilot.service.cache.ProjectCacheService;
import com.projectpilot.service.ai.AiSuggestionService;
import com.projectpilot.vo.AiSuggestionVO;
import com.projectpilot.vo.ProjectTrackingOverviewVO;
import com.projectpilot.vo.TaskStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl extends ServiceImpl<ProjectMapper, Project> implements ProjectService {

    private final CosService cosService;
    private final AiSuggestionMapper aiSuggestionMapper;
    private final AiSuggestionService aiSuggestionService;
    private final TaskMapper taskMapper;
    private final ProjectCacheService projectCacheService;
    private final AdminAccessService adminAccessService;
    private final SmartTableDataSyncService dataSyncService;

    // Limit regeneration frequency to avoid flooding external AI calls during polling.
    private static final long AI_SUGGESTION_REGEN_THROTTLE_MS = 30_000L;
    private final ConcurrentHashMap<Long, Long> aiSuggestionRegenAt = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public Project createProject(ProjectCreateRequest request, List<MultipartFile> files, Long userId) {
        Project project = new Project();
        project.setName(request.getName());
        project.setType(request.getType());
        project.setClientId(resolveClientId(request.getType(), request.getClientId()));
        project.setCreatorUserId(userId);
        project.setStatus("进行中");
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setBudget(request.getBudget());
        project.setDescription(request.getDescription());
        project.setHealthScore(80);

        // 上传附件到 COS
        if (files != null && !files.isEmpty()) {
            List<Project.CosFile> cosFiles = new ArrayList<>();
            for (MultipartFile file : files) {
                String key = cosService.uploadFile(file);
                Project.CosFile cosFile = new Project.CosFile();
                cosFile.setKey(key);
                cosFile.setName(file.getOriginalFilename());
                cosFile.setSize(file.getSize());
                cosFiles.add(cosFile);
            }
            project.setCosKeys(cosFiles);
        }

        save(project);
        dataSyncService.syncProject(project);

        // 异步调用 AI 服务生成建议
        aiSuggestionService.generateSuggestionAsync(project);

        return project;
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "project", key = "#id")
    public Project updateProject(Long id, ProjectCreateRequest request, Long userId) {
        Project project = getProjectDetail(id, userId);
        project.setName(request.getName());
        project.setType(request.getType());
        project.setClientId(resolveClientId(request.getType(), request.getClientId()));
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setBudget(request.getBudget());
        project.setDescription(request.getDescription());
        updateById(project);
        dataSyncService.syncProject(project);
        return project;
    }

    @Override
    public Page<Project> getProjectList(
            Long userId,
            String type,
            String status,
            Long clientId,
            String clientName,
            int page,
            int size
    ) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        if (!adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Project::getCreatorUserId, userId);
        }

        if (StringUtils.hasText(type)) {
            wrapper.eq(Project::getType, type);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Project::getStatus, status);
        }
        if (clientId != null) {
            wrapper.eq(Project::getClientId, clientId);
        }
        // 兼容前端透传参数：当前项目表仅持有 client_id，若仅有 clientName 暂不额外过滤，避免误筛空。
        if (clientId == null && StringUtils.hasText(clientName)) {
            // no-op
        }

        wrapper.orderByDesc(Project::getCreatedAt);

        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public Project getProjectDetail(Long id, Long userId) {
        Project project = projectCacheService.getProjectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        if (!adminAccessService.hasGlobalAccess(userId) && !project.getCreatorUserId().equals(userId)) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        return project;
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "project", key = "#id")
    public void deleteProject(Long id, Long userId) {
        getProjectDetail(id, userId);
        removeById(id);
        dataSyncService.removeSourceRecord("projects", id);
    }

    @Override
    @CacheEvict(cacheNames = "project", key = "#id")
    public void updateProjectStatus(Long id, String status, Long userId) {
        Project project = getProjectDetail(id, userId);
        project.setStatus(status);
        updateById(project);
        dataSyncService.syncProject(project);
    }

    @Override
    public AiSuggestionVO getAiSuggestion(Long projectId) {
        AiSuggestion suggestion = aiSuggestionMapper.findLatestByProjectId(projectId);

        // 如果没有建议，或者建议内容不完整（历史数据/模型返回异常），异步重新生成
        if (isSuggestionIncomplete(suggestion)) {
            Project project = getById(projectId);
            if (project != null && shouldTriggerAiSuggestionRegeneration(projectId)) {
                if (suggestion != null) {
                    aiSuggestionMapper.deleteById(suggestion.getId());
                }
                aiSuggestionService.generateSuggestionAsync(project);
            }
            AiSuggestionVO vo = new AiSuggestionVO();
            vo.setInsights(displayTextOrGenerating(
                    suggestion != null ? suggestion.getInsights() : null,
                    "AI 正在生成洞察分析，请稍后刷新页面..."
            ));
            vo.setRisks(displayTextOrGenerating(
                    suggestion != null ? suggestion.getRisks() : null,
                    "AI 正在生成风险预警，请稍后刷新页面..."
            ));
            vo.setRecommendations(displayTextOrGenerating(
                    suggestion != null ? suggestion.getRecommendations() : null,
                    "AI 正在生成执行建议，请稍后刷新页面..."
            ));
            return vo;
        }

        AiSuggestionVO vo = new AiSuggestionVO();
        vo.setInsights(suggestion.getInsights());
        vo.setRisks(suggestion.getRisks());
        vo.setRecommendations(suggestion.getRecommendations());
        vo.setSourceCases(suggestion.getSourceCases());
        return vo;
    }

    private boolean isSuggestionIncomplete(AiSuggestion suggestion) {
        if (suggestion == null) {
            return true;
        }
        if (!hasMeaningfulText(suggestion.getInsights())) {
            return true;
        }
        if (!hasMeaningfulText(suggestion.getRisks())) {
            return true;
        }
        return !hasMeaningfulText(suggestion.getRecommendations());
    }

    private boolean hasMeaningfulText(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        String normalized = text.trim();
        return !Set.of(
                "暂无洞察",
                "暂无风险预警",
                "暂无建议",
                "AI 服务暂时不可用，请稍后重试",
                "AI 正在生成洞察分析，请稍后刷新页面...",
                "AI 正在生成风险预警，请稍后刷新页面...",
                "AI 正在生成执行建议，请稍后刷新页面..."
        ).contains(normalized);
    }

    private String displayTextOrGenerating(String text, String generatingText) {
        if (!StringUtils.hasText(text)) {
            return generatingText;
        }
        String normalized = text.trim();
        // 以下文本属于“旧兜底/占位”，显示时更适合提示用户刷新等待
        if (Set.of(
                "暂无洞察",
                "暂无风险预警",
                "暂无建议",
                "AI 正在生成洞察分析，请稍后刷新页面...",
                "AI 正在生成风险预警，请稍后刷新页面...",
                "AI 正在生成执行建议，请稍后刷新页面..."
        ).contains(normalized)) {
            return generatingText;
        }
        return text;
    }

    private boolean shouldTriggerAiSuggestionRegeneration(Long projectId) {
        long now = System.currentTimeMillis();
        final boolean[] allowed = {false};
        aiSuggestionRegenAt.compute(projectId, (k, last) -> {
            if (last == null || (now - last) > AI_SUGGESTION_REGEN_THROTTLE_MS) {
                allowed[0] = true;
                return now;
            }
            return last;
        });
        return allowed[0];
    }

    @Override
    public Map<String, Object> getDashboardStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        boolean hasGlobalAccess = adminAccessService.hasGlobalAccess(userId);

        // 一次查询获取所有统计数据（解决N+1问题）
        List<Map<String, Object>> dashboardData = hasGlobalAccess
                ? getBaseMapper().selectDashboardStatsAll()
                : getBaseMapper().selectDashboardStats(userId);
        List<Map<String, Object>> highRiskProjects = hasGlobalAccess
                ? getBaseMapper().selectHighRiskProjectsAll()
                : getBaseMapper().selectHighRiskProjects(userId);

        // 项目类型分布
        Map<String, Long> typeDistribution = new HashMap<>();
        // 项目状态分布
        Map<String, Long> statusDistribution = new HashMap<>();
        int totalProjects = 0;

        for (Map<String, Object> row : dashboardData) {
            String type = (String) row.get("type");
            String status = (String) row.get("status");
            Long count = (Long) row.get("total_count");

            if (type != null) {
                typeDistribution.merge(type, count, Long::sum);
            }
            if (status != null) {
                statusDistribution.merge(status, count, Long::sum);
            }
            totalProjects += count.intValue();
        }

        stats.put("total", totalProjects);
        stats.put("typeDistribution", typeDistribution);
        stats.put("statusDistribution", statusDistribution);
        stats.put("highRiskProjects", highRiskProjects);

        return stats;
    }

    @Override
    public ProjectTrackingOverviewVO getTrackingOverview(Long projectId, Long userId) {
        Project project = getProjectDetail(projectId, userId);

        TaskStatsVO taskStats = taskMapper.selectProjectTaskStats(projectId);
        if (taskStats == null) {
            taskStats = new TaskStatsVO();
            taskStats.setTotal(0);
            taskStats.setTodoCount(0);
            taskStats.setInProgressCount(0);
            taskStats.setInReviewCount(0);
            taskStats.setDoneCount(0);
        }

        int total = taskStats.getTotal() != null ? taskStats.getTotal() : 0;
        int done = taskStats.getDoneCount() != null ? taskStats.getDoneCount() : 0;
        int open = Math.max(total - done, 0);

        LocalDate today = LocalDate.now();
        int overdueTasks = safeInt(taskMapper.countOverdueTasks(projectId, today));
        int dueIn7DaysTasks = safeInt(taskMapper.countDueBetweenTasks(projectId, today, today.plusDays(7)));
        int highPriorityOpenTasks = safeInt(taskMapper.countHighPriorityOpenTasks(projectId));

        ProjectTrackingOverviewVO vo = new ProjectTrackingOverviewVO();
        vo.setTotalTasks(total);
        vo.setDoneTasks(done);
        vo.setOpenTasks(open);
        vo.setCompletionRate(taskStats.getCompletionRate());
        vo.setOverdueTasks(overdueTasks);
        vo.setDueIn7DaysTasks(dueIn7DaysTasks);
        vo.setHighPriorityOpenTasks(highPriorityOpenTasks);

        ProgressProgression progression = computeProgression(project, today, vo.getCompletionRate());
        vo.setExpectedRate(progression.expectedRate);
        vo.setProgressGap(progression.progressGap);

        // 里程碑：使用 type='milestone' 的任务作为里程碑来源（不改库结构）
        List<ProjectTrackingOverviewVO.Milestone> milestones = buildMilestonesFromTasks(projectId, project, today, vo.getCompletionRate());
        vo.setMilestones(milestones);

        // 风险雷达：基于可量化指标生成可执行项
        vo.setRiskItems(buildRiskItems(vo));

        return vo;
    }

    private record ProgressProgression(Double expectedRate, Double progressGap) {}

    private ProgressProgression computeProgression(Project project, LocalDate today, Double completionRate) {
        if (project.getStartDate() == null || project.getEndDate() == null) {
            return new ProgressProgression(null, null);
        }
        LocalDate start = project.getStartDate();
        LocalDate end = project.getEndDate();
        if (end.isBefore(start)) {
            return new ProgressProgression(null, null);
        }

        long totalDays = ChronoUnit.DAYS.between(start, end) + 1;
        if (totalDays <= 0) {
            return new ProgressProgression(null, null);
        }

        long elapsedDays = ChronoUnit.DAYS.between(start, today) + 1;
        double expected = (double) elapsedDays / (double) totalDays * 100.0;
        expected = clampRate(expected);

        if (completionRate == null) {
            return new ProgressProgression(expected, null);
        }

        double gap = completionRate - expected;
        return new ProgressProgression(expected, gap);
    }

    private List<ProjectTrackingOverviewVO.Milestone> buildMilestonesFromTasks(
            Long projectId,
            Project project,
            LocalDate today,
            Double completionRate
    ) {
        LambdaQueryWrapper<com.projectpilot.entity.Task> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(com.projectpilot.entity.Task::getProjectId, projectId)
                .eq(com.projectpilot.entity.Task::getDeleted, 0)
                .eq(com.projectpilot.entity.Task::getType, "milestone")
                .orderByAsc(com.projectpilot.entity.Task::getDueDate)
                .orderByAsc(com.projectpilot.entity.Task::getId);
        List<com.projectpilot.entity.Task> tasks = taskMapper.selectList(wrapper);

        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }

        List<ProjectTrackingOverviewVO.Milestone> result = new ArrayList<>();
        for (com.projectpilot.entity.Task t : tasks) {
            ProjectTrackingOverviewVO.Milestone m = new ProjectTrackingOverviewVO.Milestone();
            m.setName(t.getTitle());
            m.setPlannedDate(t.getDueDate());
            m.setCurrentRate(completionRate != null ? (int) Math.round(completionRate) : null);
            m.setTargetRate(computeTargetRateByDate(project, t.getDueDate()));
            m.setStatus(resolveMilestoneStatus(t, today));
            result.add(m);
        }
        return result;
    }

    private Integer computeTargetRateByDate(Project project, LocalDate plannedDate) {
        if (plannedDate == null || project.getStartDate() == null || project.getEndDate() == null) {
            return null;
        }
        LocalDate start = project.getStartDate();
        LocalDate end = project.getEndDate();
        if (end.isBefore(start)) {
            return null;
        }
        long totalDays = ChronoUnit.DAYS.between(start, end) + 1;
        if (totalDays <= 0) {
            return null;
        }

        long elapsedDays = ChronoUnit.DAYS.between(start, plannedDate) + 1;
        double rate = (double) elapsedDays / (double) totalDays * 100.0;
        rate = clampRate(rate);
        return (int) Math.round(rate);
    }

    private String resolveMilestoneStatus(com.projectpilot.entity.Task task, LocalDate today) {
        if ("done".equalsIgnoreCase(task.getStatus())) {
            return "done";
        }
        if (task.getDueDate() != null && task.getDueDate().isBefore(today)) {
            return "delayed";
        }
        if ("in_progress".equalsIgnoreCase(task.getStatus()) || "in_review".equalsIgnoreCase(task.getStatus())) {
            return "in_progress";
        }
        return "todo";
    }

    private List<ProjectTrackingOverviewVO.RiskItem> buildRiskItems(ProjectTrackingOverviewVO vo) {
        List<ProjectTrackingOverviewVO.RiskItem> items = new ArrayList<>();

        if (vo.getOverdueTasks() != null && vo.getOverdueTasks() > 0) {
            items.add(risk(
                    "issue",
                    "high",
                    "存在逾期任务",
                    "当前项目有 " + vo.getOverdueTasks() + " 个任务已逾期且未完成。",
                    "优先清理逾期任务：按负责人拆分、设定最晚完成时间，并同步项目状态。"
            ));
        }

        if (vo.getHighPriorityOpenTasks() != null && vo.getHighPriorityOpenTasks() > 0) {
            items.add(risk(
                    "risk",
                    "high",
                    "高优先级未关闭",
                    "当前项目有 " + vo.getHighPriorityOpenTasks() + " 个 P0/P1 任务未完成。",
                    "明确Owner与截止日期，必要时冻结低优先级需求，保障关键路径。"
            ));
        }

        if (vo.getProgressGap() != null && vo.getProgressGap() < -10.0) {
            items.add(risk(
                    "risk",
                    "medium",
                    "进度落后",
                    "当前完成率低于时间线目标进度（差值 " + Math.round(vo.getProgressGap()) + "%）。",
                    "梳理关键路径，减少并行切换，拆分可交付里程碑并设定验收标准。"
            ));
        }

        if (items.isEmpty()) {
            items.add(risk(
                    "risk",
                    "low",
                    "暂无明显风险",
                    "当前项目关键指标未触发风险阈值。",
                    "保持节奏：每周复盘一次关键任务与里程碑。"
            ));
        }

        return items;
    }

    private ProjectTrackingOverviewVO.RiskItem risk(String kind, String severity, String title, String description, String action) {
        ProjectTrackingOverviewVO.RiskItem item = new ProjectTrackingOverviewVO.RiskItem();
        item.setKind(kind);
        item.setSeverity(severity);
        item.setTitle(title);
        item.setDescription(description);
        item.setAction(action);
        return item;
    }

    private int safeInt(Long v) {
        return v == null ? 0 : Math.toIntExact(v);
    }

    private double clampRate(double v) {
        if (v < 0.0) return 0.0;
        if (v > 100.0) return 100.0;
        return v;
    }

    private Long resolveClientId(String type, Long clientId) {
        if ("大客户合作".equals(type)) {
            return clientId;
        }
        return null;
    }
}
