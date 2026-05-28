package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.TaskDTO;
import com.projectpilot.entity.*;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.*;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.TaskService;
import com.projectpilot.vo.TaskStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 任务服务实现
 */
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskMapper taskMapper;
    private final TaskCommentMapper taskCommentMapper;
    private final TaskLogMapper taskLogMapper;
    private final TaskLabelMapper taskLabelMapper;
    private final TaskLabelRelationMapper taskLabelRelationMapper;
    private final UserMapper userMapper;
    private final ProjectMapper projectMapper;
    private final AdminAccessService adminAccessService;

    @Override
    public IPage<Task> getTaskList(Page<Task> page, Long projectId, Long clientId, String clientName,
                                   String status, String priority, String type, Long assigneeId,
                                   String search, Long userId) {
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();

        if (projectId != null) {
            assertProjectAccessible(projectId, userId);
            wrapper.eq(Task::getProjectId, projectId);
        } else {
            applyAccessibleTaskFilter(wrapper, userId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Task::getStatus, status);
        }
        if (StringUtils.hasText(priority)) {
            wrapper.eq(Task::getPriority, priority);
        }
        if (StringUtils.hasText(type)) {
            wrapper.eq(Task::getType, type);
        }
        if (assigneeId != null) {
            wrapper.eq(Task::getAssigneeId, assigneeId);
        }
        if (StringUtils.hasText(search)) {
            wrapper.and(w -> w.like(Task::getTitle, search)
                    .or()
                    .like(Task::getDescription, search));
        }
        applyClientScopeFilter(wrapper, clientId, clientName, userId);

        // 只查顶层任务（非子任务）
        wrapper.isNull(Task::getParentTaskId);
        wrapper.orderByAsc(Task::getSortOrder);
        wrapper.orderByDesc(Task::getCreatedAt);

        IPage<Task> result = taskMapper.selectPage(page, wrapper);
        // 填充关联字段（批量）
        batchFillTaskFields(result.getRecords());
        return result;
    }

    @Override
    public Task getTaskById(Long id, Long userId) {
        Task task = requireTaskAccess(id, userId);
        fillTaskFields(task);
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Task createTask(TaskDTO dto, Long userId) {
        if (dto.getProjectId() != null) {
            assertProjectAccessible(dto.getProjectId(), userId);
        }
        if (dto.getParentTaskId() != null) {
            requireTaskAccess(dto.getParentTaskId(), userId);
        }

        Task task = new Task();
        task.setTitle(dto.getTitle());
        task.setDescription(dto.getDescription());
        task.setStatus(dto.getStatus() != null ? dto.getStatus() : "todo");
        task.setPriority(dto.getPriority() != null ? dto.getPriority() : "P2");
        task.setType(dto.getType() != null ? dto.getType() : "task");
        task.setProjectId(dto.getProjectId());
        task.setAssigneeId(dto.getAssigneeId());
        task.setReporterId(userId);
        task.setParentTaskId(dto.getParentTaskId());
        task.setDueDate(dto.getDueDate());
        task.setEstimatedHours(dto.getEstimatedHours());
        task.setTags(dto.getTags());
        task.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);

        taskMapper.insert(task);

        // 处理标签关联
        if (dto.getLabelIds() != null && !dto.getLabelIds().isEmpty()) {
            for (Long labelId : dto.getLabelIds()) {
                TaskLabelRelation relation = new TaskLabelRelation();
                relation.setTaskId(task.getId());
                relation.setLabelId(labelId);
                taskLabelRelationMapper.insert(relation);
            }
        }

        // 记录日志
        logAction(task.getId(), userId, "created", null, null, null);

        return getTaskById(task.getId(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Task updateTask(Long id, TaskDTO dto, Long userId) {
        Task existing = requireTaskAccess(id, userId);
        if (dto.getProjectId() != null && !dto.getProjectId().equals(existing.getProjectId())) {
            assertProjectAccessible(dto.getProjectId(), userId);
        }

        // 逐字段比较并记录变更
        if (dto.getTitle() != null && !dto.getTitle().equals(existing.getTitle())) {
            logAction(id, userId, "updated", "title", existing.getTitle(), dto.getTitle());
            existing.setTitle(dto.getTitle());
        }
        if (dto.getDescription() != null && !Objects.equals(dto.getDescription(), existing.getDescription())) {
            logAction(id, userId, "updated", "description", existing.getDescription(), dto.getDescription());
            existing.setDescription(dto.getDescription());
        }
        if (dto.getStatus() != null && !dto.getStatus().equals(existing.getStatus())) {
            logAction(id, userId, "updated", "status", existing.getStatus(), dto.getStatus());
            existing.setStatus(dto.getStatus());
        }
        if (dto.getPriority() != null && !dto.getPriority().equals(existing.getPriority())) {
            logAction(id, userId, "updated", "priority", existing.getPriority(), dto.getPriority());
            existing.setPriority(dto.getPriority());
        }
        if (dto.getType() != null && !dto.getType().equals(existing.getType())) {
            logAction(id, userId, "updated", "type", existing.getType(), dto.getType());
            existing.setType(dto.getType());
        }
        if (dto.getProjectId() != null && !dto.getProjectId().equals(existing.getProjectId())) {
            logAction(id, userId, "updated", "projectId",
                    existing.getProjectId() != null ? existing.getProjectId().toString() : null,
                    dto.getProjectId().toString());
            existing.setProjectId(dto.getProjectId());
        }
        if (dto.getAssigneeId() != null && !dto.getAssigneeId().equals(existing.getAssigneeId())) {
            logAction(id, userId, "updated", "assigneeId",
                    existing.getAssigneeId() != null ? existing.getAssigneeId().toString() : null,
                    dto.getAssigneeId().toString());
            existing.setAssigneeId(dto.getAssigneeId());
        }
        if (dto.getDueDate() != null && !dto.getDueDate().equals(existing.getDueDate())) {
            logAction(id, userId, "updated", "dueDate",
                    existing.getDueDate() != null ? existing.getDueDate().toString() : null,
                    dto.getDueDate().toString());
            existing.setDueDate(dto.getDueDate());
        }
        if (dto.getEstimatedHours() != null && !dto.getEstimatedHours().equals(existing.getEstimatedHours())) {
            logAction(id, userId, "updated", "estimatedHours",
                    existing.getEstimatedHours() != null ? existing.getEstimatedHours().toString() : null,
                    dto.getEstimatedHours().toString());
            existing.setEstimatedHours(dto.getEstimatedHours());
        }
        if (dto.getParentTaskId() != null) {
            existing.setParentTaskId(dto.getParentTaskId());
        }
        if (dto.getTags() != null) {
            existing.setTags(dto.getTags());
        }
        if (dto.getSortOrder() != null) {
            existing.setSortOrder(dto.getSortOrder());
        }

        taskMapper.updateById(existing);

        // 更新标签关联
        if (dto.getLabelIds() != null) {
            // 删除旧关联
            LambdaQueryWrapper<TaskLabelRelation> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(TaskLabelRelation::getTaskId, id);
            taskLabelRelationMapper.delete(deleteWrapper);
            // 插入新关联
            for (Long labelId : dto.getLabelIds()) {
                TaskLabelRelation relation = new TaskLabelRelation();
                relation.setTaskId(id);
                relation.setLabelId(labelId);
                taskLabelRelationMapper.insert(relation);
            }
        }

        return getTaskById(id, userId);
    }

    @Override
    public void deleteTask(Long id, Long userId) {
        requireTaskAccess(id, userId);
        taskMapper.deleteById(id);
    }

    @Override
    public void deleteTasks(List<Long> ids, Long userId) {
        for (Long id : ids) {
            requireTaskAccess(id, userId);
        }
        taskMapper.deleteBatchIds(ids);
    }

    @Override
    public Map<String, List<Task>> getKanbanData(Long projectId, Long clientId, String clientName, Long userId) {
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            assertProjectAccessible(projectId, userId);
            wrapper.eq(Task::getProjectId, projectId);
        } else {
            applyAccessibleTaskFilter(wrapper, userId);
        }
        applyClientScopeFilter(wrapper, clientId, clientName, userId);
        wrapper.isNull(Task::getParentTaskId);
        wrapper.orderByAsc(Task::getSortOrder);
        wrapper.orderByDesc(Task::getCreatedAt);

        List<Task> tasks = taskMapper.selectList(wrapper);
        batchFillTaskFields(tasks);

        Map<String, List<Task>> kanban = new LinkedHashMap<>();
        kanban.put("todo", new ArrayList<>());
        kanban.put("in_progress", new ArrayList<>());
        kanban.put("in_review", new ArrayList<>());
        kanban.put("done", new ArrayList<>());

        for (Task task : tasks) {
            String status = task.getStatus() != null ? task.getStatus() : "todo";
            kanban.computeIfAbsent(status, k -> new ArrayList<>()).add(task);
        }

        return kanban;
    }

    @Override
    public Task moveTask(Long id, String status, Integer sortOrder, Long userId) {
        Task task = requireTaskAccess(id, userId);
        task.setStatus(status);
        if (sortOrder != null) {
            task.setSortOrder(sortOrder);
        }
        taskMapper.updateById(task);
        return task;
    }

    @Override
    public List<Task> getSubtasks(Long parentTaskId, Long userId) {
        requireTaskAccess(parentTaskId, userId);
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Task::getParentTaskId, parentTaskId);
        wrapper.orderByAsc(Task::getSortOrder);
        List<Task> subtasks = taskMapper.selectList(wrapper);
        batchFillTaskFields(subtasks);
        return subtasks;
    }

    @Override
    public List<TaskComment> getComments(Long taskId, Long userId) {
        requireTaskAccess(taskId, userId);
        LambdaQueryWrapper<TaskComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskComment::getTaskId, taskId);
        wrapper.orderByDesc(TaskComment::getCreatedAt);
        List<TaskComment> comments = taskCommentMapper.selectList(wrapper);

        // 批量填充用户名
        Set<Long> commentUserIds = comments.stream()
                .map(TaskComment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!commentUserIds.isEmpty()) {
            Map<Long, User> commentUserMap = userMapper.selectBatchIds(commentUserIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
            for (TaskComment comment : comments) {
                if (comment.getUserId() != null) {
                    User user = commentUserMap.get(comment.getUserId());
                    if (user != null) comment.setUserName(user.getNickname());
                }
            }
        }
        return comments;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskComment addComment(Long taskId, Long userId, String content) {
        requireTaskAccess(taskId, userId);

        TaskComment comment = new TaskComment();
        comment.setTaskId(taskId);
        comment.setUserId(userId);
        comment.setContent(content);
        taskCommentMapper.insert(comment);

        // 记录日志
        logAction(taskId, userId, "commented", null, null, content);

        // 回填用户名
        if (userId != null) {
            User user = userMapper.selectById(userId);
            if (user != null) {
                comment.setUserName(user.getNickname());
            }
        }
        return comment;
    }

    @Override
    public List<TaskLog> getLogs(Long taskId, Long userId) {
        requireTaskAccess(taskId, userId);
        LambdaQueryWrapper<TaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskLog::getTaskId, taskId);
        wrapper.orderByDesc(TaskLog::getCreatedAt);
        List<TaskLog> logs = taskLogMapper.selectList(wrapper);

        // 批量填充用户名
        Set<Long> logUserIds = logs.stream()
                .map(TaskLog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!logUserIds.isEmpty()) {
            Map<Long, User> logUserMap = userMapper.selectBatchIds(logUserIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
            for (TaskLog log : logs) {
                if (log.getUserId() != null) {
                    User user = logUserMap.get(log.getUserId());
                    if (user != null) log.setUserName(user.getNickname());
                }
            }
        }
        return logs;
    }

    @Override
    public List<TaskLabel> getLabels(Long projectId, Long userId) {
        LambdaQueryWrapper<TaskLabel> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            assertProjectAccessible(projectId, userId);
            wrapper.and(w -> w.eq(TaskLabel::getProjectId, projectId).or().isNull(TaskLabel::getProjectId));
        } else if (adminAccessService.hasGlobalAccess(userId)) {
            wrapper.orderByAsc(TaskLabel::getName);
            return taskLabelMapper.selectList(wrapper);
        } else {
            List<Long> ownedProjectIds = getOwnedProjectIds(userId);
            wrapper.and(w -> {
                if (!ownedProjectIds.isEmpty()) {
                    w.in(TaskLabel::getProjectId, ownedProjectIds).or();
                }
                w.isNull(TaskLabel::getProjectId);
            });
        }
        wrapper.orderByAsc(TaskLabel::getName);
        return taskLabelMapper.selectList(wrapper);
    }

    @Override
    public TaskLabel createLabel(TaskLabel label, Long userId) {
        if (label.getProjectId() != null) {
            assertProjectAccessible(label.getProjectId(), userId);
        }
        taskLabelMapper.insert(label);
        return label;
    }

    @Override
    public TaskStatsVO getTaskStats(Long projectId, Long userId) {
        assertProjectAccessible(projectId, userId);
        TaskStatsVO stats = taskMapper.selectProjectTaskStats(projectId);
        if (stats == null) {
            stats = new TaskStatsVO();
            stats.setTotal(0);
            stats.setTodoCount(0);
            stats.setInProgressCount(0);
            stats.setInReviewCount(0);
            stats.setDoneCount(0);
        }
        return stats;
    }

    private void applyAccessibleTaskFilter(LambdaQueryWrapper<Task> wrapper, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return;
        }
        List<Long> ownedProjectIds = getOwnedProjectIds(userId);
        wrapper.and(w -> {
            if (!ownedProjectIds.isEmpty()) {
                w.in(Task::getProjectId, ownedProjectIds).or();
            }
            w.eq(Task::getReporterId, userId).or().eq(Task::getAssigneeId, userId);
        });
    }

    private void applyClientScopeFilter(
            LambdaQueryWrapper<Task> wrapper,
            Long clientId,
            String clientName,
            Long userId
    ) {
        if (clientId != null) {
            List<Long> clientProjectIds = getClientProjectIds(clientId, userId);
            if (clientProjectIds.isEmpty()) {
                wrapper.eq(Task::getProjectId, -1L);
                return;
            }
            wrapper.in(Task::getProjectId, clientProjectIds);
            return;
        }
        // 兼容前端透传参数：任务表本身无 clientName 字段，只有 clientName 时不额外过滤，避免误筛空。
        if (StringUtils.hasText(clientName)) {
            // no-op
        }
    }

    private List<Long> getOwnedProjectIds(Long userId) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Project::getId).eq(Project::getCreatorUserId, userId);
        List<Project> projects = projectMapper.selectList(wrapper);
        return projects.stream().map(Project::getId).toList();
    }

    private List<Long> getClientProjectIds(Long clientId, Long userId) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Project::getId).eq(Project::getClientId, clientId);
        if (!adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Project::getCreatorUserId, userId);
        }
        List<Project> projects = projectMapper.selectList(wrapper);
        return projects.stream().map(Project::getId).toList();
    }

    private void assertProjectAccessible(Long projectId, Long userId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!adminAccessService.hasGlobalAccess(userId) && !Objects.equals(project.getCreatorUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private Task requireTaskAccess(Long taskId, Long userId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new RuntimeException("任务不存在");
        }
        if (!hasTaskAccess(task, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return task;
    }

    private boolean hasTaskAccess(Task task, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            return true;
        }
        if (task.getProjectId() != null) {
            Project project = projectMapper.selectById(task.getProjectId());
            return project != null && Objects.equals(project.getCreatorUserId(), userId);
        }
        return Objects.equals(task.getReporterId(), userId) || Objects.equals(task.getAssigneeId(), userId);
    }

    /**
     * 批量填充任务关联字段（替代逐条查询，消除 N+1）
     */
    private void batchFillTaskFields(List<Task> tasks) {
        if (tasks == null || tasks.isEmpty()) return;

        // 收集所有需要查询的 ID
        Set<Long> userIds = new HashSet<>();
        Set<Long> projectIds = new HashSet<>();
        List<Long> taskIds = new ArrayList<>();

        for (Task task : tasks) {
            taskIds.add(task.getId());
            if (task.getAssigneeId() != null) userIds.add(task.getAssigneeId());
            if (task.getReporterId() != null) userIds.add(task.getReporterId());
            if (task.getProjectId() != null) projectIds.add(task.getProjectId());
        }

        // 批量查用户
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        // 批量查项目
        Map<Long, Project> projectMap = projectIds.isEmpty() ? Collections.emptyMap()
                : projectMapper.selectBatchIds(projectIds).stream()
                    .collect(Collectors.toMap(Project::getId, p -> p, (a, b) -> a));

        // 批量查子任务数量（COUNT + GROUP BY）
        Map<Long, Long> subtaskCountMap;
        if (!taskIds.isEmpty()) {
            LambdaQueryWrapper<Task> subtaskWrapper = new LambdaQueryWrapper<>();
            subtaskWrapper.in(Task::getParentTaskId, taskIds)
                    .select(Task::getParentTaskId);
            List<Map<String, Object>> subtaskCounts = taskMapper.selectMaps(subtaskWrapper);
            subtaskCountMap = subtaskCounts.stream()
                    .collect(Collectors.groupingBy(
                            m -> ((Number) m.get("parent_task_id")).longValue(),
                            Collectors.counting()));
        } else {
            subtaskCountMap = Collections.emptyMap();
        }

        // 批量查评论数量（COUNT + GROUP BY）
        Map<Long, Long> commentCountMap;
        if (!taskIds.isEmpty()) {
            LambdaQueryWrapper<TaskComment> commentWrapper = new LambdaQueryWrapper<>();
            commentWrapper.in(TaskComment::getTaskId, taskIds)
                    .select(TaskComment::getTaskId);
            List<Map<String, Object>> commentCounts = taskCommentMapper.selectMaps(commentWrapper);
            commentCountMap = commentCounts.stream()
                    .collect(Collectors.groupingBy(
                            m -> ((Number) m.get("task_id")).longValue(),
                            Collectors.counting()));
        } else {
            commentCountMap = Collections.emptyMap();
        }

        // 批量查标签关系
        LambdaQueryWrapper<TaskLabelRelation> relationWrapper = new LambdaQueryWrapper<>();
        relationWrapper.in(TaskLabelRelation::getTaskId, taskIds);
        List<TaskLabelRelation> allRelations = taskLabelRelationMapper.selectList(relationWrapper);
        Map<Long, List<Long>> taskLabelIdsMap = allRelations.stream()
                .collect(Collectors.groupingBy(TaskLabelRelation::getTaskId,
                        Collectors.mapping(TaskLabelRelation::getLabelId, Collectors.toList())));

        // 批量查标签
        Set<Long> allLabelIds = allRelations.stream()
                .map(TaskLabelRelation::getLabelId).collect(Collectors.toSet());
        Map<Long, TaskLabel> labelMap = allLabelIds.isEmpty() ? Collections.emptyMap()
                : taskLabelMapper.selectBatchIds(allLabelIds).stream()
                    .collect(Collectors.toMap(TaskLabel::getId, l -> l, (a, b) -> a));

        // 回填
        for (Task task : tasks) {
            if (task.getAssigneeId() != null) {
                User assignee = userMap.get(task.getAssigneeId());
                if (assignee != null) task.setAssigneeName(assignee.getNickname());
            }
            if (task.getReporterId() != null) {
                User reporter = userMap.get(task.getReporterId());
                if (reporter != null) task.setReporterName(reporter.getNickname());
            }
            if (task.getProjectId() != null) {
                Project project = projectMap.get(task.getProjectId());
                if (project != null) task.setProjectName(project.getName());
            }
            task.setSubtaskCount(subtaskCountMap.getOrDefault(task.getId(), 0L).intValue());
            task.setCommentCount(commentCountMap.getOrDefault(task.getId(), 0L).intValue());

            List<Long> labelIds = taskLabelIdsMap.get(task.getId());
            if (labelIds != null && !labelIds.isEmpty()) {
                task.setLabels(labelIds.stream()
                        .map(labelMap::get).filter(Objects::nonNull)
                        .collect(Collectors.toList()));
            } else {
                task.setLabels(new ArrayList<>());
            }
        }
    }

    /**
     * 填充任务关联字段（单条，用于 getTaskById 等场景）
     */
    private void fillTaskFields(Task task) {
        // 负责人名称
        if (task.getAssigneeId() != null) {
            User assignee = userMapper.selectById(task.getAssigneeId());
            if (assignee != null) {
                task.setAssigneeName(assignee.getNickname());
            }
        }
        // 报告人名称
        if (task.getReporterId() != null) {
            User reporter = userMapper.selectById(task.getReporterId());
            if (reporter != null) {
                task.setReporterName(reporter.getNickname());
            }
        }
        // 项目名称
        if (task.getProjectId() != null) {
            Project project = projectMapper.selectById(task.getProjectId());
            if (project != null) {
                task.setProjectName(project.getName());
            }
        }
        // 子任务数量
        LambdaQueryWrapper<Task> subtaskWrapper = new LambdaQueryWrapper<>();
        subtaskWrapper.eq(Task::getParentTaskId, task.getId());
        task.setSubtaskCount(Math.toIntExact(taskMapper.selectCount(subtaskWrapper)));

        // 评论数量
        LambdaQueryWrapper<TaskComment> commentWrapper = new LambdaQueryWrapper<>();
        commentWrapper.eq(TaskComment::getTaskId, task.getId());
        task.setCommentCount(Math.toIntExact(taskCommentMapper.selectCount(commentWrapper)));

        // 标签
        LambdaQueryWrapper<TaskLabelRelation> relationWrapper = new LambdaQueryWrapper<>();
        relationWrapper.eq(TaskLabelRelation::getTaskId, task.getId());
        List<TaskLabelRelation> relations = taskLabelRelationMapper.selectList(relationWrapper);
        if (!relations.isEmpty()) {
            List<Long> labelIds = relations.stream()
                    .map(TaskLabelRelation::getLabelId)
                    .collect(Collectors.toList());
            List<TaskLabel> labels = taskLabelMapper.selectBatchIds(labelIds);
            task.setLabels(labels);
        } else {
            task.setLabels(new ArrayList<>());
        }
    }

    /**
     * 记录操作日志
     */
    private void logAction(Long taskId, Long userId, String action, String field,
                           String oldValue, String newValue) {
        TaskLog log = new TaskLog();
        log.setTaskId(taskId);
        log.setUserId(userId);
        log.setAction(action);
        log.setField(field);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        taskLogMapper.insert(log);
    }
}
