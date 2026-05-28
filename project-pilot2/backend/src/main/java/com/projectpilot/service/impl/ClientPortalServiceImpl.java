package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.ClientPortalToken;
import com.projectpilot.entity.ClientPortalAccessLog;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.Task;
import com.projectpilot.mapper.ClientPortalTokenMapper;
import com.projectpilot.mapper.ClientPortalAccessLogMapper;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.KbDocumentMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.mapper.TaskMapper;
import com.projectpilot.service.ClientPortalService;
import com.projectpilot.service.ClientService;
import com.projectpilot.vo.TaskStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClientPortalServiceImpl extends ServiceImpl<ClientPortalTokenMapper, ClientPortalToken> implements ClientPortalService {

    private final ClientPortalTokenMapper tokenMapper;
    private final ClientPortalAccessLogMapper accessLogMapper;
    private final ClientMapper clientMapper;
    private final ProjectMapper projectMapper;
    private final TaskMapper taskMapper;
    private final KbDocumentMapper kbDocumentMapper;
    private final ClientService clientService;

    @Override
    public ClientPortalToken generateToken(Long clientId, Map<String, Object> permissions, Long currentUserId) {
        requireManagedClient(clientId, currentUserId);

        // 创建令牌
        ClientPortalToken token = new ClientPortalToken();
        token.setClientId(clientId);
        token.setToken(UUID.randomUUID().toString().replace("-", ""));
        token.setPermissions(permissions);
        token.setExpiresAt(LocalDateTime.now().plusDays(30)); // 默认30天有效期
        token.setCreatedBy(currentUserId);

        tokenMapper.insert(token);

        log.info("客户门户令牌已生成: clientId={}, tokenId={}", clientId, token.getId());

        return token;
    }

    @Override
    public ClientPortalToken validateToken(String token) {
        LambdaQueryWrapper<ClientPortalToken> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClientPortalToken::getToken, token)
               .gt(ClientPortalToken::getExpiresAt, LocalDateTime.now());

        ClientPortalToken portalToken = tokenMapper.selectOne(wrapper);

        if (portalToken != null) {
            // 更新最后使用时间
            portalToken.setLastUsed(LocalDateTime.now());
            tokenMapper.updateById(portalToken);
        }

        return portalToken;
    }

    @Override
    public boolean revokeToken(String token, Long currentUserId) {
        LambdaQueryWrapper<ClientPortalToken> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClientPortalToken::getToken, token);

        ClientPortalToken portalToken = tokenMapper.selectOne(wrapper);
        if (portalToken == null) return false;
        requireManagedClient(portalToken.getClientId(), currentUserId);

        // 设置为已过期
        portalToken.setExpiresAt(LocalDateTime.now().minusDays(1));
        return tokenMapper.updateById(portalToken) > 0;
    }

    @Override
    public List<ClientPortalToken> getClientTokens(Long clientId, Long currentUserId) {
        requireManagedClient(clientId, currentUserId);
        LambdaQueryWrapper<ClientPortalToken> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClientPortalToken::getClientId, clientId)
               .orderByDesc(ClientPortalToken::getCreatedAt);

        return tokenMapper.selectList(wrapper);
    }

    @Override
    public void logAccess(Long tokenId, Long clientId, String action, String entityType, Long entityId, String ipAddress, String userAgent) {
        ClientPortalAccessLog log = new ClientPortalAccessLog();
        log.setTokenId(tokenId);
        log.setClientId(clientId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);

        accessLogMapper.insert(log);
    }

    @Override
    public List<Map<String, Object>> getAccessibleProjects(Long clientId, Long currentUserId) {
        assertClientAccessIfNeeded(clientId, currentUserId);
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getClientId, clientId)
               .eq(Project::getDeleted, 0)
               .orderByDesc(Project::getUpdatedAt);

        List<Project> projects = projectMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Project p : projects) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", p.getId());
            map.put("name", p.getName());
            map.put("status", p.getStatus());
            map.put("startDate", p.getStartDate());
            map.put("endDate", p.getEndDate());

            // 计算任务完成进度
            TaskStatsVO stats = taskMapper.selectProjectTaskStats(p.getId());
            int progress = 0;
            if (stats != null && stats.getTotal() != null && stats.getTotal() > 0) {
                progress = (int) Math.round(stats.getCompletionRate());
            }
            map.put("progress", progress);

            result.add(map);
        }

        return result;
    }

    @Override
    public List<Map<String, Object>> getAccessibleDocuments(Long clientId, Long currentUserId) {
        assertClientAccessIfNeeded(clientId, currentUserId);
        // 先查出客户关联的项目ID列表
        LambdaQueryWrapper<Project> projectWrapper = new LambdaQueryWrapper<>();
        projectWrapper.eq(Project::getClientId, clientId)
                      .eq(Project::getDeleted, 0)
                      .select(Project::getId);

        List<Project> projects = projectMapper.selectList(projectWrapper);

        if (projects.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> projectIds = projects.stream()
                .map(Project::getId)
                .collect(java.util.stream.Collectors.toList());

        // 通过关联表查询文档
        List<KbDocument> docs = kbDocumentMapper.selectByProjectIds(projectIds);

        List<Map<String, Object>> result = new ArrayList<>();
        for (KbDocument doc : docs) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", doc.getId());
            map.put("title", doc.getTitle());
            map.put("type", doc.getType() == 2 ? "目录" : "文档");
            map.put("updatedAt", doc.getUpdatedAt());
            map.put("spaceId", doc.getSpaceId());
            result.add(map);
        }

        return result;
    }

    @Override
    public Map<String, Object> getProjectProgress(Long clientId, Long projectId, Long currentUserId) {
        assertClientAccessIfNeeded(clientId, currentUserId);
        // 验证项目属于该客户
        LambdaQueryWrapper<Project> projectWrapper = new LambdaQueryWrapper<>();
        projectWrapper.eq(Project::getId, projectId)
                      .eq(Project::getClientId, clientId)
                      .eq(Project::getDeleted, 0);

        Project project = projectMapper.selectOne(projectWrapper);
        if (project == null) {
            throw new RuntimeException("项目不存在或无权访问");
        }

        Map<String, Object> progress = new HashMap<>();
        progress.put("projectId", project.getId());
        progress.put("projectName", project.getName());
        progress.put("status", project.getStatus());
        progress.put("startDate", project.getStartDate());
        progress.put("endDate", project.getEndDate());
        progress.put("healthScore", project.getHealthScore());

        // 任务统计
        TaskStatsVO stats = taskMapper.selectProjectTaskStats(projectId);
        int total = 0;
        int done = 0;
        int overallProgress = 0;
        if (stats != null && stats.getTotal() != null) {
            total = stats.getTotal();
            done = stats.getDoneCount() != null ? stats.getDoneCount() : 0;
            overallProgress = (int) Math.round(stats.getCompletionRate());
        }
        progress.put("overallProgress", overallProgress);
        progress.put("tasksCompleted", done);
        progress.put("tasksTotal", total);

        Map<String, Object> taskBreakdown = new HashMap<>();
        taskBreakdown.put("todo", stats != null && stats.getTodoCount() != null ? stats.getTodoCount() : 0);
        taskBreakdown.put("inProgress", stats != null && stats.getInProgressCount() != null ? stats.getInProgressCount() : 0);
        taskBreakdown.put("inReview", stats != null && stats.getInReviewCount() != null ? stats.getInReviewCount() : 0);
        taskBreakdown.put("done", done);
        progress.put("taskBreakdown", taskBreakdown);

        // 最近活动（最近更新的任务）
        List<Task> recentTasks = taskMapper.selectRecentUpdatedTasks(projectId, 10);
        List<Map<String, Object>> recentActivities = new ArrayList<>();
        for (Task task : recentTasks) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("date", task.getUpdatedAt());
            activity.put("activity", task.getTitle());
            activity.put("status", task.getStatus());
            recentActivities.add(activity);
        }
        progress.put("recentActivities", recentActivities);

        return progress;
    }

    @Override
    public Map<String, Object> getAccessStats(Long clientId, int days, Long currentUserId) {
        requireManagedClient(clientId, currentUserId);
        LocalDateTime since = LocalDateTime.now().minusDays(days);

        // 查询访问日志
        LambdaQueryWrapper<ClientPortalAccessLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClientPortalAccessLog::getClientId, clientId)
               .ge(ClientPortalAccessLog::getAccessedAt, since);

        List<ClientPortalAccessLog> logs = accessLogMapper.selectList(wrapper);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalAccess", logs.size());
        stats.put("uniqueDays", logs.stream()
                .map(l -> l.getAccessedAt().toLocalDate())
                .distinct()
                .count());

        // 按动作类型统计
        Map<String, Long> actionStats = logs.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                    ClientPortalAccessLog::getAction,
                    java.util.stream.Collectors.counting()
                ));
        stats.put("actions", actionStats);

        // 最近访问
        Optional<ClientPortalAccessLog> lastAccess = logs.stream()
                .max(Comparator.comparing(ClientPortalAccessLog::getAccessedAt));

        lastAccess.ifPresent(log -> stats.put("lastAccess", log.getAccessedAt()));

        return stats;
    }

    @Override
    public boolean updateTokenPermissions(Long tokenId, Map<String, Object> permissions, Long currentUserId) {
        ClientPortalToken token = tokenMapper.selectById(tokenId);
        if (token == null) return false;
        requireManagedClient(token.getClientId(), currentUserId);

        token.setPermissions(permissions);
        return tokenMapper.updateById(token) > 0;
    }

    @Override
    public boolean extendTokenExpiry(Long tokenId, int days, Long currentUserId) {
        ClientPortalToken token = tokenMapper.selectById(tokenId);
        if (token == null) return false;
        requireManagedClient(token.getClientId(), currentUserId);

        token.setExpiresAt(token.getExpiresAt().plusDays(days));
        return tokenMapper.updateById(token) > 0;
    }

    private void assertClientAccessIfNeeded(Long clientId, Long currentUserId) {
        if (currentUserId != null) {
            requireManagedClient(clientId, currentUserId);
        }
    }

    private void requireManagedClient(Long clientId, Long currentUserId) {
        clientService.getClientById(clientId, currentUserId);
    }
}
