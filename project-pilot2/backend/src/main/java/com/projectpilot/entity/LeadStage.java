package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 销售阶段实体
 */
@Data
@TableName("lead_stages")
public class LeadStage {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    @TableField("pipeline_id")
    private Long pipelineId;

    @TableField("probability")
    private Integer probability;

    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
