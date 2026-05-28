package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ProjectCreateRequest {
    @NotBlank(message = "项目名称不能为空")
    private String name;

    @NotBlank(message = "项目类型不能为空")
    private String type;

    private Long clientId;

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal budget;

    private String description;
}
