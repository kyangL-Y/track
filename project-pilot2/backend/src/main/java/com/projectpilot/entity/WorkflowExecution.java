package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("workflow_executions")
public class WorkflowExecution {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("workflow_id")
    private Long workflowId;

    @TableField(value = "trigger_data", typeHandler = JacksonTypeHandler.class)
    private Object triggerData;

    @TableField("execution_status")
    private String executionStatus; // running, completed, failed, cancelled

    @TableField("steps_executed")
    private Integer stepsExecuted;

    @TableField("total_steps")
    private Integer totalSteps;

    @TableField(value = "result", typeHandler = JacksonTypeHandler.class)
    private Object result;

    @TableField("error_message")
    private String errorMessage;

    @TableField("started_at")
    private LocalDateTime startedAt;

    @TableField("completed_at")
    private LocalDateTime completedAt;
}