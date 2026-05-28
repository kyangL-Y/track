package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 销售管道实体
 */
@Data
@TableName("lead_pipelines")
public class LeadPipeline {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Boolean isDefault;

    private Integer rottenDays;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
