package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("project_health_metrics")
public class ProjectHealthMetrics {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("project_id")
    private Long projectId;

    @TableField("health_score")
    private BigDecimal healthScore; // 0-100

    @TableField("schedule_adherence")
    private BigDecimal scheduleAdherence;

    @TableField("budget_utilization")
    private BigDecimal budgetUtilization;

    @TableField("team_velocity")
    private BigDecimal teamVelocity;

    @TableField("risk_count")
    private Integer riskCount;

    @TableField(value = "ai_prediction", typeHandler = JacksonTypeHandler.class)
    private Object aiPrediction;

    @TableField(value = "calculated_at", fill = FieldFill.INSERT)
    private LocalDateTime calculatedAt;
}