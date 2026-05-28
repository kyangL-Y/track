package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "projects", autoResultMap = true)
public class Project {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;  // 大客户合作、内部活动、供应商对接、市场推广、其他

    private Long clientId;

    private Long creatorUserId;

    private String status;  // 进行中、已完成、延期

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal budget;

    private BigDecimal actualCost;  // 实际成本

    private Integer riskCount;  // 风险数量

    private String description;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<CosFile> cosKeys;

    private Integer healthScore;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    @Data
    public static class CosFile {
        private String key;
        private String name;
        private Long size;
    }
}
