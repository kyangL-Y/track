package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 任务 DTO
 */
@Data
public class TaskDTO {

    @NotBlank(message = "任务标题不能为空")
    @Size(max = 200, message = "任务标题长度不能超过200")
    private String title;

    private String description;

    private String status;

    private String priority;

    private String type;

    private Long projectId;

    private Long assigneeId;

    private Long reporterId;

    private Long parentTaskId;

    private LocalDate dueDate;

    private BigDecimal estimatedHours;

    private List<String> tags;

    private Integer sortOrder;

    private List<Long> labelIds;
}
