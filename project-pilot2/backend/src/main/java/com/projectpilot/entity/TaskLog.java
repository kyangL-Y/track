package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 任务变更日志实体
 */
@Data
@TableName("task_logs")
public class TaskLog {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;

    private Long userId;

    /**
     * 操作类型: created/updated/deleted/commented
     */
    private String action;

    /**
     * 变更字段
     */
    private String field;

    private String oldValue;

    private String newValue;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    // 非DB字段
    @TableField(exist = false)
    private String userName;
}
