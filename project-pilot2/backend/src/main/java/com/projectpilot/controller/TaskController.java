package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.dto.TaskDTO;
import com.projectpilot.entity.Task;
import com.projectpilot.entity.TaskComment;
import com.projectpilot.entity.TaskLabel;
import com.projectpilot.entity.TaskLog;
import com.projectpilot.service.TaskService;
import com.projectpilot.vo.TaskStatsVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 任务控制器
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "任务管理", description = "任务分配、跟踪与状态管理")
public class TaskController {

    private final TaskService taskService;

    /**
     * 分页查询任务列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "15") Integer perPage,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) String clientName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String search,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        Page<Task> pageParam = new Page<>(page, perPage);
        return Result.success(taskService.getTaskList(
                pageParam,
                projectId,
                clientId,
                clientName,
                status,
                priority,
                type,
                assigneeId,
                search,
                userId
        ));
    }

    /**
     * 创建任务
     */
    @PostMapping
    public Result<Task> create(
            @Valid @RequestBody TaskDTO dto,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.createTask(dto, userId));
    }

    /**
     * 获取任务详情
     */
    @GetMapping("/{id}")
    public Result<Task> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getTaskById(id, userId));
    }

    /**
     * 更新任务
     */
    @PutMapping("/{id}")
    public Result<Task> update(
            @PathVariable Long id,
            @Valid @RequestBody TaskDTO dto,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.updateTask(id, dto, userId));
    }

    /**
     * 删除任务
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        taskService.deleteTask(id, userId);
        return Result.success();
    }

    /**
     * 批量删除任务
     */
    @DeleteMapping
    public Result<Void> batchDelete(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        taskService.deleteTasks(ids, userId);
        return Result.success();
    }

    /**
     * 看板数据
     */
    @GetMapping("/kanban")
    public Result<Map<String, List<Task>>> kanban(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) String clientName,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getKanbanData(projectId, clientId, clientName, userId));
    }

    /**
     * 看板拖拽移动
     */
    @PutMapping("/{id}/move")
    public Result<Task> move(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        String status = (String) payload.get("status");
        Integer sortOrder = payload.get("sortOrder") != null
                ? Integer.valueOf(payload.get("sortOrder").toString()) : null;
        return Result.success(taskService.moveTask(id, status, sortOrder, userId));
    }

    /**
     * 获取子任务
     */
    @GetMapping("/{id}/subtasks")
    public Result<List<Task>> subtasks(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getSubtasks(id, userId));
    }

    /**
     * 获取任务评论
     */
    @GetMapping("/{id}/comments")
    public Result<List<TaskComment>> comments(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getComments(id, userId));
    }

    /**
     * 添加任务评论
     */
    @PostMapping("/{id}/comments")
    public Result<TaskComment> addComment(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        String content = payload.get("content");
        return Result.success(taskService.addComment(id, userId, content));
    }

    /**
     * 获取任务变更日志
     */
    @GetMapping("/{id}/logs")
    public Result<List<TaskLog>> logs(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getLogs(id, userId));
    }

    /**
     * 获取标签列表
     */
    @GetMapping("/labels")
    public Result<List<TaskLabel>> labels(
            @RequestParam(required = false) Long projectId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getLabels(projectId, userId));
    }

    /**
     * 创建标签
     */
    @PostMapping("/labels")
    public Result<TaskLabel> createLabel(
            @RequestBody TaskLabel label,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.createLabel(label, userId));
    }

    /**
     * 获取任务统计
     */
    @GetMapping("/stats")
    public Result<TaskStatsVO> stats(
            @RequestParam Long projectId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getTaskStats(projectId, userId));
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
