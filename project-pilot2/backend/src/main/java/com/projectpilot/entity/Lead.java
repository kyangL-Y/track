package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 线索实体
 */
@Data
@TableName("leads")
public class Lead {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String description;

    private BigDecimal leadValue;

    /**
     * 状态: 0=进行中, 1=已赢单, 2=已输单
     */
    private Integer status;

    private String lostReason;

    private LocalDateTime closedAt;

    private LocalDate expectedCloseDate;

    private Long userId;

    private Long personId;

    private Long leadSourceId;

    private Long leadTypeId;

    private Long leadPipelineId;

    private Long leadStageId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
