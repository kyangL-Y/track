package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 任务-标签关联实体
 */
@Data
@TableName("task_label_relations")
public class TaskLabelRelation {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;

    private Long labelId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
