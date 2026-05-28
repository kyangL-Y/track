package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProjectStatusUpdateRequest {
    @NotBlank(message = "状态不能为空")
    private String status;
}
