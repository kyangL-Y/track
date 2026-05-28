package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务实体
 */
@Data
@TableName(value = "tasks", autoResultMap = true)
public class Task {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String description;

    /**
     * 状态: todo/in_progress/in_review/done
     */
    private String status;

    /**
     * 优先级: P0/P1/P2/P3
     */
    private String priority;

    /**
     * 类型: task/bug/feature/improvement
     */
    private String type;

    private Long projectId;

    private Long assigneeId;

    private Long reporterId;

    private Long parentTaskId;

    private Long milestoneId;

    private LocalDate dueDate;

    private BigDecimal estimatedHours;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> tags;

    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    // 非DB字段
    @TableField(exist = false)
    private String assigneeName;

    @TableField(exist = false)
    private String reporterName;

    @TableField(exist = false)
    private String projectName;

    @TableField(exist = false)
    private Integer subtaskCount;

    @TableField(exist = false)
    private Integer commentCount;

    @TableField(exist = false)
    private List<TaskLabel> labels;
}
