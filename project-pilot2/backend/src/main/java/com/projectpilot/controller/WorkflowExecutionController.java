package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.WorkflowExecution;
import com.projectpilot.service.WorkflowExecutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workflows/executions")
@RequiredArgsConstructor
public class WorkflowExecutionController {

    private final WorkflowExecutionService executionService;

    /**
     * 执行工作流
     */
    @PostMapping("/{workflowId}/execute")
    public Result<WorkflowExecution> executeWorkflow(
            @PathVariable Long workflowId,
            @RequestBody(required = false) Map<String, Object> triggerData) {
        WorkflowExecution execution = executionService.executeWorkflow(workflowId, triggerData);
        return Result.success(execution);
    }

    /**
     * 获取工作流执行历史
     */
    @GetMapping("/history/{workflowId}")
    public Result<List<WorkflowExecution>> getExecutionHistory(@PathVariable Long workflowId) {
        List<WorkflowExecution> history = executionService.getExecutionHistory(workflowId);
        return Result.success(history);
    }

    /**
     * 获取执行详情
     */
    @GetMapping("/{executionId}")
    public Result<WorkflowExecution> getExecutionDetail(@PathVariable Long executionId) {
        WorkflowExecution execution = executionService.getExecutionDetail(executionId);
        return Result.success(execution);
    }

    /**
     * 取消执行
     */
    @PostMapping("/{executionId}/cancel")
    public Result<?> cancelExecution(@PathVariable Long executionId) {
        boolean success = executionService.cancelExecution(executionId);
        return success ? Result.success() : Result.error("取消失败");
    }

    /**
     * 重试执行
     */
    @PostMapping("/{executionId}/retry")
    public Result<WorkflowExecution> retryExecution(@PathVariable Long executionId) {
        WorkflowExecution newExecution = executionService.retryExecution(executionId);
        return Result.success(newExecution);
    }

    /**
     * 获取正在执行的实例
     */
    @GetMapping("/running")
    public Result<List<WorkflowExecution>> getRunningExecutions() {
        List<WorkflowExecution> running = executionService.getRunningExecutions();
        return Result.success(running);
    }
}