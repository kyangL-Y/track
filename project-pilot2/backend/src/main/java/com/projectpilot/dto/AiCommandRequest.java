package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.Map;

@Data
public class AiCommandRequest {
    @NotBlank(message = "命令不能为空")
    private String command;
    private Map<String, Object> params;
}
