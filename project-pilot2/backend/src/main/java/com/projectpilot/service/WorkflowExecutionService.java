package com.projectpilot.service;

import com.projectpilot.entity.WorkflowExecution;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface WorkflowExecutionService extends IService<WorkflowExecution> {

    /**
     * 执行工作流
     */
    WorkflowExecution executeWorkflow(Long workflowId, Map<String, Object> triggerData);

    /**
     * 获取工作流执行历史
     */
    List<WorkflowExecution> getExecutionHistory(Long workflowId);

    /**
     * 获取执行详情
     */
    WorkflowExecution getExecutionDetail(Long executionId);

    /**
     * 取消执行
     */
    boolean cancelExecution(Long executionId);

    /**
     * 重试执行
     */
    WorkflowExecution retryExecution(Long executionId);

    /**
     * 获取正在执行的实例
     */
    List<WorkflowExecution> getRunningExecutions();
}